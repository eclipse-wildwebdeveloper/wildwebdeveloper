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
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.references;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.DocumentMatcherEntry;

/**
 * POJO representing a single xml.references entry with document matcher and
 * reference expressions.
 */
public class XMLReferencesEntry extends DocumentMatcherEntry {

	private String prefix;
	private List<XMLReferenceExpression> expressions;

	public XMLReferencesEntry() {
		this.expressions = new ArrayList<>();
	}

	@Override
	public XMLReferencesEntry setPattern(String pattern) {
		return (XMLReferencesEntry) super.setPattern(pattern);
	}

	@Override
	public XMLReferencesEntry setNamespaceURI(List<String> namespaceURI) {
		return (XMLReferencesEntry) super.setNamespaceURI(namespaceURI);
	}

	@Override
	public XMLReferencesEntry setRootElement(List<String> rootElement) {
		return (XMLReferencesEntry) super.setRootElement(rootElement);
	}

	@Override
	public XMLReferencesEntry setPublicId(List<String> publicId) {
		return (XMLReferencesEntry) super.setPublicId(publicId);
	}

	@Override
	public XMLReferencesEntry setSystemId(List<String> systemId) {
		return (XMLReferencesEntry) super.setSystemId(systemId);
	}

	@Override
	public XMLReferencesEntry setGrammarURI(List<String> grammarURI) {
		return (XMLReferencesEntry) super.setGrammarURI(grammarURI);
	}

	public String getPrefix() {
		return prefix;
	}

	public XMLReferencesEntry setPrefix(String prefix) {
		this.prefix = prefix;
		return this;
	}

	public List<XMLReferenceExpression> getExpressions() {
		return expressions;
	}

	public void setExpressions(List<XMLReferenceExpression> expressions) {
		this.expressions = expressions;
	}

	public static class XMLReferenceExpression {
		private String from;
		private String to;
		private String prefix;
		private Boolean multiple;

		public XMLReferenceExpression() {
		}

		public XMLReferenceExpression(String from, String to) {
			this.from = from;
			this.to = to;
		}

		public String getFrom() {
			return from;
		}

		public void setFrom(String from) {
			this.from = from;
		}

		public String getTo() {
			return to;
		}

		public void setTo(String to) {
			this.to = to;
		}

		public String getPrefix() {
			return prefix;
		}

		public void setPrefix(String prefix) {
			this.prefix = prefix;
		}

		public Boolean getMultiple() {
			return multiple;
		}

		public void setMultiple(Boolean multiple) {
			this.multiple = multiple;
		}
	}

	public XMLReferencesEntry addExpression(String from, String to) {
		getExpressions().add(new XMLReferenceExpression(from, to));
		return this;

	}
}
