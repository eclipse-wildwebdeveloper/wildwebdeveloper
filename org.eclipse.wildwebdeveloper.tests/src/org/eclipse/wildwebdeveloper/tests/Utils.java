/*******************************************************************************
 * Copyright (c) 2019, 2026 Red Hat Inc. and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *   Mickael Istria (Red Hat Inc.) - initial implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.lsp4e.LSPEclipseUtils;
import org.eclipse.lsp4e.LanguageServerWrapper;
import org.eclipse.lsp4e.LanguageServers;
import org.eclipse.lsp4e.LanguageServiceAccessor;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.tests.harness.util.DisplayHelper;
import org.eclipse.ui.texteditor.AbstractTextEditor;
import org.eclipse.wildwebdeveloper.embedder.node.NodeJSManager;

public class Utils {

	public static final String LSP4E_DIAGNOSTIC_MARKER = "org.eclipse.lsp4e.diagnostic"; //$NON-NLS-1$

	private static final long NPM_INSTALL_TIMEOUT_MINUTES = 10;

	/**
	 * Provisions a project that's part of the "testProjects"
	 *
	 * @param folderName the folderName under "testProjects" to provision from
	 * @return the provisioned project
	 * @throws CoreException
	 * @throws IOException
	 */
	public static IProject provisionTestProject(String folderName) throws CoreException, IOException {
		URL url = FileLocator.find(Platform.getBundle("org.eclipse.wildwebdeveloper.tests"),
				Path.fromPortableString("testProjects/" + folderName), null);
		assertNotNull(url, "Test project folder \"" + folderName + "\" not found");
		File folder = new File(FileLocator.toFileURL(url).getFile());
		assertTrue(folder.isDirectory(), "Test project folder " + folder + " does not exist");
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject("testProject" + System.nanoTime());
		project.create(null);
		project.open(null);
		java.nio.file.Path sourceFolder = folder.toPath();
		java.nio.file.Path destFolder = project.getLocation().toFile().toPath();
		List<java.nio.file.Path> sources;
		try (Stream<java.nio.file.Path> walk = Files.walk(sourceFolder)) {
			sources = walk.toList();
		}
		for (java.nio.file.Path source : sources) {
			try {
				Files.copy(source, destFolder.resolve(sourceFolder.relativize(source)),
						StandardCopyOption.REPLACE_EXISTING);
			} catch (DirectoryNotEmptyException e) {
				// Ignore
			}
		}
		project.refreshLocal(IResource.DEPTH_INFINITE, new NullProgressMonitor());
		return project;
	}

	/**
	 * Runs <code>npm install</code> in the given directory and fails the test if it
	 * doesn't complete successfully in time.
	 *
	 * @param directory the directory containing the <code>package.json</code>
	 */
	public static void npmInstall(File directory) throws IOException, InterruptedException {
		ProcessBuilder builder = NodeJSManager
				.prepareNPMProcessBuilder("install", "--no-bin-links", "--ignore-scripts", "--no-fund") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
				.directory(directory);
		File log = File.createTempFile("npm-install", ".log"); //$NON-NLS-1$ //$NON-NLS-2$
		try {
			// a single output file, so a process filling one pipe can't block on the other
			Process process = builder.redirectErrorStream(true).redirectOutput(log).start();
			boolean finished = process.waitFor(NPM_INSTALL_TIMEOUT_MINUTES, TimeUnit.MINUTES);
			if (!finished) {
				process.destroyForcibly();
			}
			String output = Files.readString(log.toPath());
			System.out.println(builder.command() + "\n" + output);
			assertTrue(finished, "npm install did not finish within " + NPM_INSTALL_TIMEOUT_MINUTES + " minutes");
			assertEquals(0, process.exitValue(), "npm install didn't complete properly");
		} finally {
			log.delete();
		}
	}

	/**
	 * Returns the LSP4E diagnostic markers of the given resource, failing the test
	 * if they can't be read.
	 */
	public static IMarker[] getDiagnostics(IResource resource) {
		try {
			return resource.findMarkers(LSP4E_DIAGNOSTIC_MARKER, true, IResource.DEPTH_ZERO);
		} catch (CoreException e) {
			return fail("Cannot read diagnostics of " + resource, e);
		}
	}

	/**
	 * Waits until the given resource has an LSP4E diagnostic marker.
	 *
	 * @return <code>true</code> if a diagnostic was found before the timeout
	 */
	public static boolean waitForDiagnostic(IResource resource, long timeoutMs) {
		return waitForDiagnostic(resource, timeoutMs, marker -> true);
	}

	/**
	 * Waits until the given resource has an LSP4E diagnostic marker matching the
	 * given predicate.
	 *
	 * @return <code>true</code> if a matching diagnostic was found before the timeout
	 */
	public static boolean waitForDiagnostic(IResource resource, long timeoutMs, Predicate<IMarker> predicate) {
		return DisplayHelper.waitForCondition(PlatformUI.getWorkbench().getDisplay(), timeoutMs,
				() -> Arrays.stream(getDiagnostics(resource)).anyMatch(predicate));
	}

	/**
	 * @return a predicate matching markers whose message contains the given text
	 */
	public static Predicate<IMarker> messageContains(String text) {
		return marker -> marker.getAttribute(IMarker.MESSAGE, "").contains(text); //$NON-NLS-1$
	}

	/**
	 * Waits until the language server with the given id is running and has the
	 * document opened, and until all the other language servers of the document
	 * (e.g. ESLint next to JS/TS) are initialized, failing the test otherwise.
	 * Requests through {@link LanguageServers#forDocument(IDocument)} wait for all
	 * of them, so a server still starting makes such requests time out.
	 *
	 * @param document the document opened in an editor
	 * @param serverId the id of the language server definition, e.g.
	 *                 <code>org.eclipse.wildwebdeveloper.jsts</code>
	 * @return the language server wrapper
	 */
	@SuppressWarnings("restriction")
	public static LanguageServerWrapper waitForLanguageServer(IDocument document, String serverId, long timeoutMs) {
		long deadline = System.currentTimeMillis() + timeoutMs;
		AtomicReference<LanguageServerWrapper> server = new AtomicReference<>();
		boolean connected = DisplayHelper.waitForCondition(PlatformUI.getWorkbench().getDisplay(), timeoutMs, () -> {
			server.set(LanguageServiceAccessor.getStartedWrappers(document, null, false).stream()
					.filter(w -> serverId.equals(w.serverDefinition.id)).findFirst().orElse(null));
			return server.get() != null && server.get().isActive()
					&& server.get().isConnectedTo(LSPEclipseUtils.toUri(document));
		});
		assertTrue(connected, "Language server " + serverId + " did not start or connect to the document within "
				+ timeoutMs + " ms");
		CompletableFuture<List<String>> allInitialized = LanguageServers.forDocument(document)
				.collectAll((wrapper, _) -> CompletableFuture.completedFuture(wrapper.serverDefinition.id));
		assertTrue(
				DisplayHelper.waitForCondition(PlatformUI.getWorkbench().getDisplay(),
						Math.max(0, deadline - System.currentTimeMillis()), allInitialized::isDone),
				"Not all language servers of the document were initialized within " + timeoutMs + " ms");
		allInitialized.join();
		return server.get();
	}

	public static ISourceViewer getViewer(AbstractTextEditor editor) {
		return (ISourceViewer) editor.getAdapter(ITextViewer.class);
	}

}
