/*******************************************************************************
 * Copyright (c) 2016, 2026 Red Hat Inc. and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *   Mickael Istria (Red Hat Inc.) - initial implementation
 *   Andrew Obuchowicz (Red Hat Inc.) - Add ESLint support
 *   Pierre-Yves Bigourdan - Allow using TypeScript version specified by project
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.jsts;

import static org.eclipse.wildwebdeveloper.jsts.ui.preferences.JSTSPreferenceServerConstants.*;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.ILog;
import org.eclipse.lsp4j.DidChangeConfigurationParams;
import org.eclipse.lsp4j.InitializeResult;
import org.eclipse.lsp4j.jsonrpc.messages.Message;
import org.eclipse.lsp4j.jsonrpc.messages.ResponseMessage;
import org.eclipse.lsp4j.services.LanguageServer;
import org.eclipse.wildwebdeveloper.Activator;
import org.eclipse.wildwebdeveloper.embedder.node.NodeJSManager;
import org.eclipse.wildwebdeveloper.jsts.ui.preferences.JSTSLanguagePreferences;
import org.eclipse.wildwebdeveloper.ui.preferences.ProcessStreamConnectionProviderWithPreference;

public class JSTSLanguageServer extends ProcessStreamConnectionProviderWithPreference {

	public static final String JSTS_LANGUAGE_SERVER_ID = "org.eclipse.wildwebdeveloper.jsts";

	private static final String[] SUPPORTED_SECTIONS = { "typescript", "javascript" };

	/** By default, every handled request is logged as Info, which floods the Eclipse log. */
	private static final int NATIVE_LOG_VERBOSITY_WARNING = 4;

	private static String tsserverPath;

	private List<String> tsserverCommands = List.of();

	private boolean runContentMappers;

	public JSTSLanguageServer() {
		super(JSTS_LANGUAGE_SERVER_ID, Activator.getDefault().getPreferenceStore(), SUPPORTED_SECTIONS);
		List<String> commands = new ArrayList<>();
		commands.add(NodeJSManager.getNodeJsLocation().getAbsolutePath());
		try {
			URL url = FileLocator
					.toFileURL(JSTSLanguageServer.class.getResource("/node_modules/typescript-language-server/lib/cli.mjs"));
			File nodeModules = new File(url.getPath()).getParentFile().getParentFile().getParentFile();
			tsserverPath = new File(nodeModules, "typescript/lib/tsserver.js").getAbsolutePath();
			commands.add(new File(url.getPath()).getAbsolutePath());
			commands.add("--stdio");
			tsserverCommands = List.copyOf(commands);
			setCommands(commands);
			//URL nodeDependencies = FileLocator.toFileURL(getClass().getResource("/"));
			//setWorkingDirectory(nodeDependencies.getPath()); // Required for typescript-eslint-language-service to find
																// it's dependencies

		} catch (IOException e) {
			ILog.get().error(e.getMessage(), e);
		}
	}

	@Override
	public Object getInitializationOptions(URI rootUri) {
		// LSP4E calls this right before start(), and it is the first time the project
		// is known, so this is the place to select the server to run for it.
		boolean useProjectVersion = TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION_PROJECT.equals(getTypeScriptVersion());
		List<String> nativeCommands = getNativeCommands(rootUri);
		runContentMappers = !nativeCommands.isEmpty() && isRunContentMappers();
		if (!nativeCommands.isEmpty()) {
			setCommands(nativeCommands);
			return Map.of("logVerbosity", NATIVE_LOG_VERBOSITY_WARNING, "runExternalCode", runContentMappers);
		}
		setCommands(tsserverCommands);

		Map<String, Object> options = new HashMap<>();
		// plugins
		List<TypeScriptPlugin> plugins = new ArrayList<>();
		try {
//			plugins.add(new TypeScriptPlugin("@angular/language-service"));
			plugins.add(new TypeScriptPlugin("typescript-plugin-css-modules"));
			plugins.add(new TypeScriptPlugin("ts-lit-plugin"));
			plugins.add(new TypeScriptPlugin("@vue/typescript-plugin", "@vue/language-server", new String[] {"vue"}));
			options.put("plugins", plugins.stream().map(TypeScriptPlugin::toMap).toArray());

			// If the tsserver path is not explicitly specified, tsserver will use the local
			// TypeScript version installed as part of the project's dependencies, if found.
			if (!useProjectVersion) {
				Map<String, String> tsServer = new HashMap<>();
				tsServer.put("path", tsserverPath);
				tsServer.put("nodePath", NodeJSManager.getNodeJsLocation().getAbsolutePath());
				options.put("tsserver", tsServer);
			}
		} catch (IOException e) {
			ILog.get().error(e.getMessage(), e);
		}
		String maxTsServerMemory = System.getProperty("org.eclipse.wildwebdeveloper.maxTsServerMemory");
		if (maxTsServerMemory != null) {
			options.put("maxTsServerMemory", maxTsServerMemory);
		}

		options.put("disableAutomaticTypingAcquisition", true);  // not working on mac/linux
		options.put("hostInfo", "Eclipse");
		options.put("watchOptions", new HashMap<>());

		return options;
	}

	/**
	 * TypeScript 7+ has no tsserver and no support for its plugins, but is a
	 * language server itself.
	 *
	 * @return the commands running TypeScript 7+ as language server, or empty if
	 *         tsserver has to be used for the project
	 */
	private static List<String> getNativeCommands(URI rootUri) {
		if (ProjectTypeScript.isVueProject(rootUri)) {
			return List.of(); // the Vue language server sends requests to tsserver
		}
		return switch (getTypeScriptVersion()) {
		case TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION_PROJECT -> ProjectTypeScript.findNativeTsc(rootUri)
				// The script runs the executable for this platform
				.map(tsc -> List.of(NodeJSManager.getNodeJsLocation().getAbsolutePath(), tsc.toString(), "--lsp", "--stdio"))
				.orElse(List.of());
		case TYPESCRIPT_PREFERENCES_TSSERVER_TYPESCRIPT_VERSION_ECLIPSE_7 -> EclipseTypeScript.findNativeTsc()
				.map(tsc -> List.of(tsc.toString(), "--lsp", "--stdio")).orElseGet(() -> {
					ILog.get().warn("TypeScript 7 is not installed or not available for this platform, using TypeScript 6");
					return List.of();
				});
		default -> List.of();
		};
	}

	@Override
	protected ProcessBuilder createProcessBuilder() {
		ProcessBuilder builder = super.createProcessBuilder();
		if (runContentMappers) {
			// The server starts content mappers with the "node" found on the PATH, which
			// is not there when only the embedded Node.js is available
			Map<String, String> environment = builder.environment();
			String pathKey = environment.keySet().stream().filter("PATH"::equalsIgnoreCase).findFirst() // "Path" on Windows
					.orElse("PATH");
			environment.merge(pathKey, NodeJSManager.getNodeJsLocation().getAbsoluteFile().getParent(),
					(path, node) -> node + File.pathSeparator + path);
		}
		return builder;
	}

	@Override
	protected Object createSettings() {
		return getSettings();
	}

	/**
	 * @return the JavaScript and TypeScript settings, by section
	 */
	static Map<String, Object> getSettings() {
		Map<String, Object> settings = new HashMap<>();
		// javascript
		settings.putAll(JSTSLanguagePreferences.JS.getGlobalSettings());
		// typescript
		settings.putAll(JSTSLanguagePreferences.TS.getGlobalSettings());
		return settings;
	}

	@Override
	public void handleMessage(Message message, LanguageServer languageServer, URI rootUri) {
		if (message instanceof ResponseMessage responseMessage) {
			if (responseMessage.getResult() instanceof InitializeResult) {
				// enable validation: so far, no better way found than changing conf after init.
				DidChangeConfigurationParams params = new DidChangeConfigurationParams(createSettings());
				languageServer.getWorkspaceService().didChangeConfiguration(params);
			}
		}
	}
}
