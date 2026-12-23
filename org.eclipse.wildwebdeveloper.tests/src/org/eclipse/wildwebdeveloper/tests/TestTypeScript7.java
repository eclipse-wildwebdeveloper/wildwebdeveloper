/*******************************************************************************
 * Copyright (c) 2026 Aleksandar Kurtakov and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *   Aleksandar Kurtakov - initial implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.tests;

import static org.eclipse.wildwebdeveloper.jsts.ui.preferences.JSTSPreferenceServerConstants.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.text.IDocument;
import org.eclipse.lsp4e.LSPEclipseUtils;
import org.eclipse.lsp4e.LanguageServerWrapper;
import org.eclipse.lsp4e.LanguageServers;
import org.eclipse.lsp4j.DefinitionParams;
import org.eclipse.lsp4j.DocumentFormattingParams;
import org.eclipse.lsp4j.FormattingOptions;
import org.eclipse.lsp4j.InlayHint;
import org.eclipse.lsp4j.InlayHintParams;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.TextDocumentIdentifier;
import org.eclipse.lsp4j.TextEdit;
import org.eclipse.lsp4j.services.LanguageServer;
import org.eclipse.lsp4j.services.TextDocumentService;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.tests.harness.util.DisplayHelper;
import org.eclipse.ui.texteditor.AbstractTextEditor;
import org.eclipse.wildwebdeveloper.Activator;
import org.eclipse.wildwebdeveloper.embedder.node.NodeJSManager;
import org.eclipse.wildwebdeveloper.jsts.EclipseTypeScript;
import org.eclipse.wildwebdeveloper.jsts.JSTSLanguageServer;
import org.eclipse.wildwebdeveloper.jsts.ProjectTypeScript;
import org.eclipse.wildwebdeveloper.jsts.ui.preferences.JSTSLanguagePreferences;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests using the language server of TypeScript 7+, either installed in the
 * project or shipped with Eclipse.
 */
@ExtendWith(AllCleanRule.class)
@SuppressWarnings("restriction")
class TestTypeScript7 {

	private static final String CONTENT = "const count = 1+2;\nconst text: string = count;\n";

	private final IPreferenceStore preferences = Activator.getDefault().getPreferenceStore();

	private final List<String> serverLog = new CopyOnWriteArrayList<>();
	private final ILogListener logListener = (status, plugin) -> {
		if (status.getMessage().contains("[LS:JavaScript-TypeScript Language Server]")) {
			serverLog.add(status.getMessage());
		}
	};

	private IProject project;

	@BeforeEach
	void setUpProject() throws Exception {
		project = ResourcesPlugin.getWorkspace().getRoot().getProject(getClass().getName() + System.nanoTime());
		project.create(null);
		project.open(null);
		Platform.addLogListener(logListener);
	}

	@AfterEach
	void resetPreferences() {
		Platform.removeLogListener(logListener);
		preferences.setToDefault(TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION);
		preferences.setToDefault(TYPESCRIPT_PREFERENCES_RUN_CONTENT_MAPPERS);
		preferences.setToDefault(JSTSLanguagePreferences.TS.inlayHints_includeInlayVariableTypeHints);
		preferences.setToDefault(JSTSLanguagePreferences.TS.format_insertSpaceBeforeAndAfterBinaryOperators);
	}

	@Test
	void testProjectVersion() throws Exception {
		installTypeScript7();
		preferences.setValue(TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION,
				TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION_PROJECT);
		checkNativeServer();
	}

	@Test
	void testEclipseVersion7() throws Exception {
		assertTrue(EclipseTypeScript.findNativeTsc().isPresent(), "TypeScript 7 is not shipped for this platform");
		preferences.setValue(TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION,
				TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION_ECLIPSE_7);
		checkNativeServer();
	}

	@Test
	void testVueProjectUsesTsserver() throws Exception {
		Path vue = Files.createDirectories(project.getLocation().toPath().resolve("node_modules/vue"));
		Files.writeString(vue.resolve("package.json"), "{}");
		preferences.setValue(TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION,
				TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION_ECLIPSE_7);
		checkBundledTsserver();
	}

	@Test
	void testChangeInOtherFileRefreshesDiagnostics() throws Exception {
		preferences.setValue(TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION,
				TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION_ECLIPSE_7);
		IFile other = project.getFile("other.ts");
		other.create("export const a = 1;".getBytes(StandardCharsets.UTF_8), true, false, null);
		IFile file = project.getFile("test.ts");
		file.create("import { b } from './other';\nb;\n".getBytes(StandardCharsets.UTF_8), true, false, null);
		open(file);
		Predicate<IMarker> missing = Utils.messageContains("no exported member");
		assertTrue(Utils.waitForDiagnostic(file, 20000, missing), "Diagnostic not published");

		other.setContents("export const b = 1;".getBytes(StandardCharsets.UTF_8), true, false, null);
		assertTrue(
				DisplayHelper.waitForCondition(PlatformUI.getWorkbench().getDisplay(), 20000,
						() -> Arrays.stream(Utils.getDiagnostics(file)).noneMatch(missing)),
				"Diagnostic not removed after the change of the other file");
	}

	@Test
	void testCssModulesContentMapper() throws Exception {
		preferences.setValue(TYPESCRIPT_PREFERENCES_RUN_CONTENT_MAPPERS, true);
		IFile file = createCssModulesProject();
		IDocument document = open(file);

		Predicate<IMarker> missing = Utils.messageContains("Property 'missing' does not exist");
		assertTrue(Utils.waitForDiagnostic(file, 20000, missing),
				"Classes of the CSS module not known");

		var definition = getServer(document).getTextDocumentService()
				.definition(new DefinitionParams(new TextDocumentIdentifier(LSPEclipseUtils.toUri(document).toString()),
						new Position(1, 9)))
				.get(10, TimeUnit.SECONDS);
		String target = definition.isLeft() ? definition.getLeft().get(0).getUri()
				: definition.getRight().get(0).getTargetUri();
		assertTrue(target.endsWith("/app.module.css"), target);

		// Changes of the CSS module have to reach the server
		project.getFile("app.module.css").setContents(".title, .missing {}".getBytes(StandardCharsets.UTF_8), true, false,
				null);
		assertTrue(
				DisplayHelper.waitForCondition(PlatformUI.getWorkbench().getDisplay(), 20000,
						() -> Arrays.stream(Utils.getDiagnostics(file)).noneMatch(missing)),
				"Class added to the CSS module not known");
	}

	@Test
	void testContentMappersNotRunByDefault() throws Exception {
		IFile file = createCssModulesProject();
		open(file);
		assertTrue(Utils.waitForDiagnostic(file, 20000, Utils.messageContains("app.module.css' is not a module")),
				"Content mapper has to run only when allowed");
	}

	@Test
	void testContentMappersUseNodeOfEclipse() {
		class TestServer extends JSTSLanguageServer {
			String getPath() {
				getInitializationOptions(project.getLocationURI());
				return createProcessBuilder().environment().entrySet().stream()
						.filter(entry -> "PATH".equalsIgnoreCase(entry.getKey())).findFirst().orElseThrow().getValue();
			}
		}
		String node = NodeJSManager.getNodeJsLocation().getAbsoluteFile().getParent() + File.pathSeparator;
		TestServer server = new TestServer();
		preferences.setValue(TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION,
				TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION_ECLIPSE_7);
		String defaultPath = server.getPath();
		preferences.setValue(TYPESCRIPT_PREFERENCES_RUN_CONTENT_MAPPERS, true);
		assertEquals(node + defaultPath, server.getPath());
		preferences.setToDefault(TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION);
		assertEquals(defaultPath, server.getPath(), "TypeScript 6 has no content mappers");
	}

	private IFile createCssModulesProject() throws Exception {
		preferences.setValue(TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION,
				TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION_ECLIPSE_7);
		Path location = project.getLocation().toPath();
		Files.writeString(location.resolve("package.json"),
				"{\"name\":\"css-modules\",\"private\":true,\"devDependencies\":{\"css-modules-content-mapper\":\"1.0.1\"}}");
		Utils.npmInstall(location.toFile());
		Files.writeString(location.resolve("tsconfig.json"), """
				{
				  "compilerOptions": { "strict": true, "module": "esnext", "moduleResolution": "bundler", "noEmit": true },
				  "contentMappers": [{ "package": "css-modules-content-mapper" }]
				}
				""");
		Files.writeString(location.resolve("app.module.css"), ".title {}");
		Files.writeString(location.resolve("test.ts"), """
				import styles from "./app.module.css";
				styles.title;
				styles.missing;
				""");
		project.refreshLocal(IResource.DEPTH_INFINITE, null);
		return project.getFile("test.ts");
	}

	private void checkNativeServer() throws Exception {
		preferences.setValue(JSTSLanguagePreferences.TS.inlayHints_includeInlayVariableTypeHints, true);

		IFile file = createFile();
		IDocument document = open(file);
		LanguageServerWrapper server = Utils.waitForLanguageServer(document, JSTSLanguageServer.JSTS_LANGUAGE_SERVER_ID,
				20000);
		assertNull(server.getServerCapabilities().getExecuteCommandProvider(),
				"typescript-language-server used instead of the one of TypeScript 7");

		assertTrue(Utils.waitForDiagnostic(file, 20000, Utils.messageContains("not assignable to type 'string'")),
				"Diagnostic not published");

		TextDocumentService service = getServer(document).getTextDocumentService();
		TextDocumentIdentifier id = new TextDocumentIdentifier(LSPEclipseUtils.toUri(document).toString());
		List<InlayHint> hints = service
				.inlayHint(new InlayHintParams(id, new Range(new Position(0, 0), new Position(2, 0))))
				.get(10, TimeUnit.SECONDS);
		assertNotNull(hints, "Inlay hint preferences not applied");
		assertEquals(1, hints.size());

		assertFalse(format(service, id).isEmpty(), "No spaces added around the operator");
		// Changing a preference has to reach the running server
		preferences.setValue(JSTSLanguagePreferences.TS.format_insertSpaceBeforeAndAfterBinaryOperators, false);
		assertTrue(DisplayHelper.waitForCondition(PlatformUI.getWorkbench().getDisplay(), 10000,
				() -> format(service, id).stream().noneMatch(edit -> " ".equals(edit.getNewText()))),
				"Formatter preference change not applied");

		assertEquals(List.of(), serverLog.stream().filter(message -> message.contains("[Info]")).toList(),
				"Info messages of the server have to stay out of the Eclipse log");
	}

	@Test
	void testEclipseVersionIgnoresProjectTypeScript() throws Exception {
		installTypeScript7();
		checkBundledTsserver();
	}

	private void checkBundledTsserver() throws Exception {
		IFile file = createFile();
		LanguageServerWrapper server = Utils.waitForLanguageServer(open(file), JSTSLanguageServer.JSTS_LANGUAGE_SERVER_ID,
				20000);
		assertNotNull(server.getServerCapabilities().getExecuteCommandProvider(),
				"The bundled typescript-language-server is not used");
		assertTrue(Utils.waitForDiagnostic(file, 20000, Utils.messageContains("not assignable to type 'string'")),
				"Diagnostic not published");
	}

	@Test
	void testFindNativeTsc(@TempDir Path root) throws Exception {
		Path nested = Files.createDirectories(root.resolve("packages/app"));
		assertEquals(Optional.empty(), ProjectTypeScript.findNativeTsc(null));

		Path tsc = fakeTypeScript(root, "7.1.2", "bin/tsc");
		assertEquals(Optional.of(tsc), ProjectTypeScript.findNativeTsc(root.toUri()));
		assertEquals(Optional.of(tsc), ProjectTypeScript.findNativeTsc(nested.toUri()), "Hoisted dependency not found");

		Path tscJs = fakeTypeScript(root, "7.2.0-dev.20261217.1", "./bin/tsc.js");
		assertEquals(Optional.of(tscJs), ProjectTypeScript.findNativeTsc(root.toUri()), "Launcher of 7.2 not found");

		fakeTypeScript(nested, "6.0.3", "bin/tsc");
		assertEquals(Optional.empty(), ProjectTypeScript.findNativeTsc(nested.toUri()), "The closest version has to win");

		Path packageJson = root.resolve("node_modules/typescript/package.json");
		Files.writeString(packageJson, "{}");
		assertEquals(Optional.empty(), ProjectTypeScript.findNativeTsc(root.toUri()));
		Files.writeString(packageJson, "not json");
		assertEquals(Optional.empty(), ProjectTypeScript.findNativeTsc(root.toUri()));
	}

	private static Path fakeTypeScript(Path project, String version, String tsc) throws Exception {
		Path typescript = project.resolve("node_modules/typescript");
		Files.createDirectories(typescript.resolve("bin"));
		Files.writeString(typescript.resolve("package.json"),
				"{\"version\":\"" + version + "\",\"bin\":{\"tsc\":\"" + tsc + "\"}}");
		return Files.writeString(typescript.resolve(tsc).normalize(), "");
	}

	private void installTypeScript7() throws Exception {
		Path location = project.getLocation().toPath();
		Files.writeString(location.resolve("package.json"),
				"{\"name\":\"typescript7\",\"private\":true,\"devDependencies\":{\"typescript\":\"7.1.2\"}}");
		Utils.npmInstall(location.toFile());
	}

	private IFile createFile() throws Exception {
		IFile file = project.getFile("test.ts");
		file.create(CONTENT.getBytes(StandardCharsets.UTF_8), true, false, null);
		return file;
	}

	private static IDocument open(IFile file) throws Exception {
		return LSPEclipseUtils.getDocument((AbstractTextEditor) IDE
				.openEditor(PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage(), file));
	}

	private static LanguageServer getServer(IDocument document) throws Exception {
		return LanguageServers.forDocument(document)
				.collectAll((wrapper, server) -> CompletableFuture.completedFuture(
						JSTSLanguageServer.JSTS_LANGUAGE_SERVER_ID.equals(wrapper.serverDefinition.id) ? server : null))
				.get(10, TimeUnit.SECONDS).stream().filter(Objects::nonNull).findFirst().orElseThrow();
	}

	private static List<? extends TextEdit> format(TextDocumentService service, TextDocumentIdentifier id) {
		try {
			List<? extends TextEdit> edits = service
					.formatting(new DocumentFormattingParams(id, new FormattingOptions(4, true)))
					.get(10, TimeUnit.SECONDS);
			return edits == null ? List.of() : edits;
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}
}
