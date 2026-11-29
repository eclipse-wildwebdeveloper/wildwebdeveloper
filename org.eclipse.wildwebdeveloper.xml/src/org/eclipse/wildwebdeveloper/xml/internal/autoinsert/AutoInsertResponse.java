/*******************************************************************************
 * Copyright (c) 2026 Red Hat Inc. and others.
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *  Angelo ZERR (Red Hat Inc.) - initial implementation
 */
package org.eclipse.wildwebdeveloper.xml.internal.autoinsert;

import org.eclipse.lsp4j.Range;

/**
 * Auto Insert LSP response.
 *
 */
public class AutoInsertResponse {

	public String snippet;
	public Range range;

	public AutoInsertResponse(String snippet, Range range) {
		this.snippet = snippet;
		this.range = range;
	}

	public AutoInsertResponse(String snippet) {
		this.snippet = snippet;
	}
}