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
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.references;

import static org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.XMLPreferenceServerConstants.XML_PREFERENCES_REFERENCES;

import java.util.Collection;
import java.util.List;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.TableLayout;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;
import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.XMLPreferenceInitializer;
import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.AbstractDocumentMatcherPreferencePage;
import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.references.XMLReferencesEntry.XMLReferenceExpression;

/**
 * Preference page for xml.references — specifies cross-element references via
 * XPath from/to expressions.
 */
public class XMLReferencesPreferencePage extends AbstractDocumentMatcherPreferencePage<XMLReferencesEntry> {

	public static final String PAGE_ID = "org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.references.XMLReferencesPreferencePage";

	@Override
	public String getDescription() {
		return Messages.XMLReferencesPreferencePage_description;
	}

	@Override
	protected String getGroupTitle() {
		return Messages.XMLReferencesPreferencePage_entries;
	}

	@Override
	protected String getPreferenceKey() {
		return XML_PREFERENCES_REFERENCES.preferenceId;
	}

	@Override
	protected Class<XMLReferencesEntry> getEntryClass() {
		return XMLReferencesEntry.class;
	}

	@Override
	protected Collection<? extends XMLReferencesEntry> getDefaultEntries() {
		return XMLPreferenceInitializer.DEFAULT_REFERENCES;
	}
	
	@Override
	protected void createAdditionalColumns(TableViewer viewer, TableLayout tableLayout) {
		TableViewerColumn expressionsCol = new TableViewerColumn(viewer, org.eclipse.swt.SWT.NONE);
		expressionsCol.getColumn().setText(Messages.XMLReferencesPreferencePage_column_expressions);
		tableLayout.addColumnData(new ColumnWeightData(50, 120, true));
		expressionsCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				XMLReferencesEntry entry = (XMLReferencesEntry) element;
				List<XMLReferenceExpression> exprs = entry.getExpressions();
				if (exprs == null || exprs.isEmpty())
					return "0";
				if (exprs.size() == 1) {
					XMLReferenceExpression expr = exprs.get(0);
					String from = expr.getFrom() != null ? expr.getFrom() : "";
					String to = expr.getTo() != null ? expr.getTo() : "";
					return from + " → " + to;
				}
				return String.valueOf(exprs.size()) + " expressions";
			}
		});
	}

	@Override
	protected Dialog createEntryDialog(XMLReferencesEntry entry) {
		return new XMLReferencesEntryDialog(getShell(), entry);
	}

	@Override
	protected XMLReferencesEntry getDialogResult(Dialog dialog) {
		return ((XMLReferencesEntryDialog) dialog).getResult();
	}
}