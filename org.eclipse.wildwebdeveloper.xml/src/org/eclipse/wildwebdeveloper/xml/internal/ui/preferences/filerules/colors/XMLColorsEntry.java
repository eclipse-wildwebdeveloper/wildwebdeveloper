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
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.colors;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.DocumentMatcherEntry;

/**
 * POJO representing a single xml.colors entry with document matcher and XPath
 * expressions.
 */
public class XMLColorsEntry extends DocumentMatcherEntry {

	private List<XMLColorsExpression> expressions;

	public XMLColorsEntry() {
		this.expressions = new ArrayList<>();
	}

	@Override
	public XMLColorsEntry setPattern(String pattern) {
		return (XMLColorsEntry) super.setPattern(pattern);
	}

	public XMLColorsEntry addExpression(String xpath) {
		expressions.add(new XMLColorsExpression(xpath));
		return this;
	}

	public List<XMLColorsExpression> getExpressions() {
		return expressions;
	}

	public void setExpressions(List<XMLColorsExpression> expressions) {
		this.expressions = expressions;
	}

	public static class XMLColorsExpression {
		private String xpath;

		public XMLColorsExpression() {
		}

		public XMLColorsExpression(String xpath) {
			this.xpath = xpath;
		}

		public String getXpath() {
			return xpath;
		}

		public void setXpath(String xpath) {
			this.xpath = xpath;
		}
	}

}
