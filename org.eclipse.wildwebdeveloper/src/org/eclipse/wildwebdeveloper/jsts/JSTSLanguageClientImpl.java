/*******************************************************************************
 * Copyright (c) 2023, 2026 Red Hat Inc. and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *   Victor Rubezhny (Red Hat Inc.) - initial implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.jsts;

import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.filebuffers.FileBuffers;
import org.eclipse.core.filebuffers.IFileBuffer;
import org.eclipse.lsp4e.LSPEclipseUtils;
import org.eclipse.lsp4e.LanguageServerWrapper;
import org.eclipse.lsp4e.LanguageServiceAccessor;
import org.eclipse.lsp4e.client.DefaultLanguageClient;
import org.eclipse.lsp4j.ConfigurationItem;
import org.eclipse.lsp4j.ConfigurationParams;
import org.eclipse.lsp4j.DocumentDiagnosticParams;
import org.eclipse.lsp4j.MessageParams;
import org.eclipse.lsp4j.MessageType;
import org.eclipse.lsp4j.PublishDiagnosticsParams;
import org.eclipse.lsp4j.Registration;
import org.eclipse.lsp4j.RegistrationParams;
import org.eclipse.lsp4j.TextDocumentIdentifier;
import org.eclipse.lsp4j.jsonrpc.services.JsonNotification;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

public class JSTSLanguageClientImpl extends DefaultLanguageClient {

	private static final Pattern GLOB_WILDCARD = Pattern.compile("[*?{\\[]");

	@JsonNotification(value = "$/typescriptVersion")
	public void typescriptVersion(Map<String, String> tsInfo) {
		logMessage(new MessageParams(MessageType.Info,
				"Typescript Server version info: " + (tsInfo != null ? tsInfo.toString() : "not provided")));
	}

	@Override
	public CompletableFuture<List<Object>> configuration(ConfigurationParams params) {
		// Requested by the language server of TypeScript 7+
		return CompletableFuture.supplyAsync(() -> {
			Map<String, Object> settings = JSTSLanguageServer.getSettings();
			List<Object> result = new ArrayList<>();
			for (ConfigurationItem item : params.getItems()) {
				result.add(settings.get(item.getSection())); // null for unsupported sections
			}
			return result;
		});
	}

	@Override
	public CompletableFuture<Void> registerCapability(RegistrationParams params) {
		for (Registration registration : params.getRegistrations()) {
			if ("workspace/didChangeWatchedFiles".equals(registration.getMethod())
					&& registration.getRegisterOptions() instanceof JsonObject options
					&& options.get("watchers") instanceof JsonArray watchers) {
				watchers.forEach(watcher -> useRelativePattern(watcher.getAsJsonObject()));
			}
		}
		return super.registerCapability(params);
	}

	/**
	 * The language server of TypeScript 7+ watches absolute patterns like
	 * <code>/project/**&#47;*</code>. LSP4E matches them against paths relative to the
	 * project, so it would never report a change. It handles relative patterns
	 * correctly.
	 */
	private static void useRelativePattern(JsonObject watcher) {
		if (!(watcher.get("globPattern") instanceof JsonPrimitive globPattern)) {
			return; // relative already
		}
		String pattern = globPattern.getAsString();
		Matcher wildcard = GLOB_WILDCARD.matcher(pattern);
		int baseEnd = pattern.lastIndexOf('/', wildcard.find() ? wildcard.start() : pattern.length());
		if (baseEnd <= 0) {
			return;
		}
		Path base = Path.of(pattern.substring(0, baseEnd));
		if (base.isAbsolute()) {
			JsonObject relativePattern = new JsonObject();
			relativePattern.addProperty("baseUri", base.toUri().toString());
			relativePattern.addProperty("pattern", pattern.substring(baseEnd + 1));
			watcher.add("globPattern", relativePattern);
		}
	}

	@Override
	public CompletableFuture<Void> refreshDiagnostics() {
		// Requested by the language server of TypeScript 7+ when a change affects other
		// files. LSP4E then asks for the diagnostics of the workspace, which this server
		// does not support, so ask for those of the open documents.
		return CompletableFuture.supplyAsync(() -> {
			List<CompletableFuture<?>> requests = new ArrayList<>();
			for (LanguageServerWrapper wrapper : LanguageServiceAccessor.getStartedWrappers(null, true)) {
				if (wrapper.getLanguageClient() != this) {
					continue;
				}
				for (IFileBuffer buffer : FileBuffers.getTextFileBufferManager().getFileBuffers()) {
					URI uri = LSPEclipseUtils.toUri(buffer);
					if (uri != null && wrapper.isConnectedTo(uri)) {
						requests.add(refreshDiagnostics(uri.toString()));
					}
				}
			}
			return requests.toArray(CompletableFuture[]::new);
		}).thenCompose(CompletableFuture::allOf);
	}

	private CompletableFuture<Void> refreshDiagnostics(String uri) {
		return getLanguageServer().getTextDocumentService()
				.diagnostic(new DocumentDiagnosticParams(new TextDocumentIdentifier(uri))).thenAccept(report -> {
					if (report.isLeft()) { // otherwise unchanged
						publishDiagnostics(new PublishDiagnosticsParams(uri, report.getLeft().getItems()));
					}
				});
	}
}
