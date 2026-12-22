/*******************************************************************************
 * Copyright (c) 2019, 2026 Red Hat Inc. and others.
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *  Mickael Istria (Red Hat Inc.) - initial implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.tests;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.lsp4e.LanguageServiceAccessor;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.intro.IIntroPart;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.eclipse.ui.tests.harness.util.DisplayHelper;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

public class AllCleanRule implements BeforeEachCallback, AfterEachCallback {

	private static final long PROCESS_EXIT_TIMEOUT_MS = 10_000;

	private void clearProjects() {
		PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage().closeAllEditors(false);
		processUIEvents();

		LanguageServiceAccessor.clearStartedServers();
		waitForLanguageServerProcessesToExit();

		for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects()) {
			try {
				project.close(null);
			} catch (CoreException e) {
				e.printStackTrace();
			}
		}
		processUIEvents();

		for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects()) {
			try {
				project.delete(true, null);
			} catch (CoreException e) {
				e.printStackTrace();
			}
		}
	}

	private static void processUIEvents() {
		Display display = PlatformUI.getWorkbench().getDisplay();
		while (display.readAndDispatch()) {
			// process all pending events
		}
	}

	/**
	 * Language servers are stopped asynchronously, wait for their processes to be
	 * gone so they don't hold files of the projects about to be deleted or overlap
	 * with the servers of the next test.
	 */
	private static void waitForLanguageServerProcessesToExit() {
		boolean exited = DisplayHelper.waitForCondition(PlatformUI.getWorkbench().getDisplay(),
				PROCESS_EXIT_TIMEOUT_MS, () -> languageServerProcesses().isEmpty());
		if (!exited) {
			System.err.println("Language server processes still running: " + languageServerProcesses().stream()
					.map(p -> p.pid() + " " + p.info().commandLine().orElse("?")).collect(Collectors.joining(", ")));
		}
	}

	/**
	 * @return the running child processes that are language servers: Node.js
	 *         ones, the Java one of the XML language server and the native one of
	 *         TypeScript 7+, which replaces its Node.js launcher. Other children,
	 *         such as sandboxed image loaders started by GTK, live as long as the
	 *         workbench.
	 */
	private static List<ProcessHandle> languageServerProcesses() {
		return ProcessHandle.current().children().filter(ProcessHandle::isAlive).filter(p -> {
			String name = p.info().command().map(Path::of).map(Path::getFileName).map(Path::toString).orElse("")
					.replaceFirst("\\.exe$", "");
			return name.equals("node") || name.equals("java") || name.equals("tsc");
		}).toList();
	}

	@Override
	public void beforeEach(ExtensionContext context) throws Exception {
		closeIntro();
		enableLogging();
		clearProjects();
	}

	public static void closeIntro() {
		IIntroPart intro = PlatformUI.getWorkbench().getIntroManager().getIntro();
		if (intro != null) {
			PlatformUI.getWorkbench().getIntroManager().closeIntro(intro);
		}
		IWorkbenchPage activePage = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		for (IViewReference ref : activePage.getViewReferences()) {
			activePage.hideView(ref);
		}
	}

	public static void enableLogging() {
		ScopedPreferenceStore prefs = new ScopedPreferenceStore(InstanceScope.INSTANCE, "org.eclipse.lsp4e");
		prefs.putValue("org.eclipse.wildwebdeveloper.angular.file.logging.enabled", Boolean.toString(true));
		prefs.putValue("org.eclipse.wildwebdeveloper.astro.file.logging.enabled", Boolean.toString(true));
		prefs.putValue("org.eclipse.wildwebdeveloper.jsts.file.logging.enabled", Boolean.toString(true));
		prefs.putValue("org.eclipse.wildwebdeveloper.css.file.logging.enabled", Boolean.toString(true));
		prefs.putValue("org.eclipse.wildwebdeveloper.html.file.logging.enabled", Boolean.toString(true));
		prefs.putValue("org.eclipse.wildwebdeveloper.json.file.logging.enabled", Boolean.toString(true));
		prefs.putValue("org.eclipse.wildwebdeveloper.markdown.file.logging.enabled", Boolean.toString(true));
		prefs.putValue("org.eclipse.wildwebdeveloper.xml.file.logging.enabled", Boolean.toString(true));
		prefs.putValue("org.eclipse.wildwebdeveloper.yaml.file.logging.enabled", Boolean.toString(true));
		prefs.putValue("org.eclipse.wildwebdeveloper.eslint.file.logging.enabled", Boolean.toString(true));
		prefs.putValue("org.eclipse.wildwebdeveloper.vue.file.logging.enabled", Boolean.toString(true));

	}

	@Override
	public void afterEach(ExtensionContext context) throws Exception {
		clearProjects();
	}
}
