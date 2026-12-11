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
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules;

import java.util.List;
import java.util.Objects;

public class DocumentMatcherEntry {

	private String pattern;
	private List<String> namespaceURI;
	private List<String> rootElement;
	private List<String> publicId;
	private List<String> systemId;
	private List<String> grammarURI;

	public DocumentMatcherEntry() {
	}

	public DocumentMatcherEntry(String pattern) {
		this.pattern = pattern;
	}

	public String getPattern() {
		return pattern;
	}

	public DocumentMatcherEntry setPattern(String pattern) {
		this.pattern = pattern;
		return this;
	}

	public List<String> getNamespaceURI() {
		return namespaceURI;
	}

	public DocumentMatcherEntry setNamespaceURI(List<String> namespaceURI) {
		this.namespaceURI = namespaceURI;
		return this;
	}

	public List<String> getRootElement() {
		return rootElement;
	}

	public DocumentMatcherEntry setRootElement(List<String> rootElement) {
		this.rootElement = rootElement;
		return this;
	}

	public List<String> getPublicId() {
		return publicId;
	}

	public DocumentMatcherEntry setPublicId(List<String> publicId) {
		this.publicId = publicId;
		return this;
	}

	public List<String> getSystemId() {
		return systemId;
	}

	public DocumentMatcherEntry setSystemId(List<String> systemId) {
		this.systemId = systemId;
		return this;
	}

	public List<String> getGrammarURI() {
		return grammarURI;
	}

	public DocumentMatcherEntry setGrammarURI(List<String> grammarURI) {
		this.grammarURI = grammarURI;
		return this;
	}

	@Override
	public String toString() {
		return "DocumentMatcherEntry{" + "pattern='" + pattern + '\'' + ", namespaceURI='" + namespaceURI + '\''
				+ ", rootElement='" + rootElement + '\'' + ", publicId='" + publicId + '\'' + ", systemId='" + systemId
				+ '\'' + ", grammarURI='" + grammarURI + '\'' + '}';
	}
}
