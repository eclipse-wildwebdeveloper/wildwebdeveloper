/*******************************************************************************
 * Copyright (c) 2026 Red Hat Inc. and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *  Angelo ZERR (Red Hat Inc.) - initial implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules;

/**
 * Types of document matchers (excluding pattern which is handled separately).
 */
public enum MatcherType {
	NAMESPACE_URI("Namespace URI"),
	ROOT_ELEMENT("Root Element"),
	PUBLIC_ID("Public ID"),
	SYSTEM_ID("System ID"),
	GRAMMAR_URI("Grammar URI");

	private final String label;

	MatcherType(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

	@Override
	public String toString() {
		return label;
	}
}
