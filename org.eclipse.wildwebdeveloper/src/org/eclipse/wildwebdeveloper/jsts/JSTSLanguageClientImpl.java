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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.eclipse.lsp4e.client.DefaultLanguageClient;
import org.eclipse.lsp4j.ConfigurationItem;
import org.eclipse.lsp4j.ConfigurationParams;
import org.eclipse.lsp4j.MessageParams;
import org.eclipse.lsp4j.MessageType;
import org.eclipse.lsp4j.jsonrpc.services.JsonNotification;

public class JSTSLanguageClientImpl extends DefaultLanguageClient {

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
}
