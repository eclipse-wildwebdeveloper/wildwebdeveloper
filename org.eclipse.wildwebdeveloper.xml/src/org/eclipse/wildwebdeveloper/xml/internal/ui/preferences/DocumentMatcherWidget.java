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
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences;

import com.google.gson.JsonObject;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;

/**
 * SWT composite that exposes the DocumentMatcher fields (pattern,
 * namespaceURI, rootElement, publicId, systemId, grammarURI).
 * Reused by both XMLColorsEntryDialog and XMLReferencesEntryDialog.
 */
public class DocumentMatcherWidget extends Composite {

	private final Text patternText;
	private final Text namespaceURIText;
	private final Text rootElementText;
	private final Text publicIdText;
	private final Text systemIdText;
	private final Text grammarURIText;

	public DocumentMatcherWidget(Composite parent, int style) {
		super(parent, style);
		setLayout(new GridLayout(2, false));

		createLabel(this, Messages.DocumentMatcherWidget_pattern);
		patternText = createText(this);

		createLabel(this, Messages.DocumentMatcherWidget_namespaceURI);
		namespaceURIText = createText(this);

		createLabel(this, Messages.DocumentMatcherWidget_rootElement);
		rootElementText = createText(this);

		createLabel(this, Messages.DocumentMatcherWidget_publicId);
		publicIdText = createText(this);

		createLabel(this, Messages.DocumentMatcherWidget_systemId);
		systemIdText = createText(this);

		createLabel(this, Messages.DocumentMatcherWidget_grammarURI);
		grammarURIText = createText(this);
	}

	private static Label createLabel(Composite parent, String text) {
		Label label = new Label(parent, SWT.NONE);
		label.setText(text);
		label.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));
		return label;
	}

	private static Text createText(Composite parent) {
		Text text = new Text(parent, SWT.BORDER | SWT.SINGLE);
		text.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		return text;
	}

	public Text getPatternText() { return patternText; }

	public String getPattern() { return patternText.getText().trim(); }
	public void setPattern(String v) { patternText.setText(v != null ? v : ""); }

	public String getNamespaceURI() { return namespaceURIText.getText().trim(); }
	public void setNamespaceURI(String v) { namespaceURIText.setText(v != null ? v : ""); }

	public String getRootElement() { return rootElementText.getText().trim(); }
	public void setRootElement(String v) { rootElementText.setText(v != null ? v : ""); }

	public String getPublicId() { return publicIdText.getText().trim(); }
	public void setPublicId(String v) { publicIdText.setText(v != null ? v : ""); }

	public String getSystemId() { return systemIdText.getText().trim(); }
	public void setSystemId(String v) { systemIdText.setText(v != null ? v : ""); }

	public String getGrammarURI() { return grammarURIText.getText().trim(); }
	public void setGrammarURI(String v) { grammarURIText.setText(v != null ? v : ""); }

	/** Populates fields from a JSON object representing a DocumentMatcher entry. */
	public void loadFromJson(JsonObject obj) {
		setPattern(getStringOrEmpty(obj, "pattern"));
		setNamespaceURI(getStringOrEmpty(obj, "namespaceURI"));
		setRootElement(getStringOrEmpty(obj, "rootElement"));
		setPublicId(getStringOrEmpty(obj, "publicId"));
		setSystemId(getStringOrEmpty(obj, "systemId"));
		setGrammarURI(getStringOrEmpty(obj, "grammarURI"));
	}

	/** Saves non-empty fields into the given JSON object. */
	public void saveToJson(JsonObject obj) {
		putIfNotEmpty(obj, "pattern", getPattern());
		putIfNotEmpty(obj, "namespaceURI", getNamespaceURI());
		putIfNotEmpty(obj, "rootElement", getRootElement());
		putIfNotEmpty(obj, "publicId", getPublicId());
		putIfNotEmpty(obj, "systemId", getSystemId());
		putIfNotEmpty(obj, "grammarURI", getGrammarURI());
	}

	private static String getStringOrEmpty(JsonObject obj, String key) {
		return obj.has(key) ? obj.get(key).getAsString() : "";
	}

	private static void putIfNotEmpty(JsonObject obj, String key, String value) {
		if (value != null && !value.isEmpty()) {
			obj.addProperty(key, value);
		}
	}
}
