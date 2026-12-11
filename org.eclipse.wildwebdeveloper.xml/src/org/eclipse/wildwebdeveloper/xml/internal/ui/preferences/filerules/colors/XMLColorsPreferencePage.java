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
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.colors;

import static org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.XMLPreferenceServerConstants.XML_PREFERENCES_COLORS;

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
import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.colors.XMLColorsEntry.XMLColorsExpression;

/**
 * Preference page for xml.colors — specifies which XML elements contain color
 * values via XPath.
 */
public class XMLColorsPreferencePage extends AbstractDocumentMatcherPreferencePage<XMLColorsEntry> {

	public static final String PAGE_ID = "org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.colors.XMLColorsPreferencePage";

	@Override
	public String getDescription() {
		return Messages.XMLColorsPreferencePage_description;
	}

	@Override
	protected String getGroupTitle() {
		return Messages.XMLColorsPreferencePage_entries;
	}

	@Override
	protected String getPreferenceKey() {
		return XML_PREFERENCES_COLORS.preferenceId;
	}

	@Override
	protected Class<XMLColorsEntry> getEntryClass() {
		return XMLColorsEntry.class;
	}

	@Override
	protected int getPatternColumnWeight() {
		return 60;
	}

	@Override
	protected int getPatternColumnMinWidth() {
		return 150;
	}
	
	@Override
	protected Collection<? extends XMLColorsEntry> getDefaultEntries() {
		return XMLPreferenceInitializer.DEFAULT_COLORS;
	}

	@Override
	protected void createAdditionalColumns(TableViewer viewer, TableLayout tableLayout) {
		TableViewerColumn expressionsCol = new TableViewerColumn(viewer, org.eclipse.swt.SWT.NONE);
		expressionsCol.getColumn().setText(Messages.XMLColorsPreferencePage_column_expressions);
		tableLayout.addColumnData(new ColumnWeightData(40, 100, true));
		expressionsCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				XMLColorsEntry entry = (XMLColorsEntry) element;
				List<XMLColorsExpression> exprs = entry.getExpressions();
				if (exprs == null || exprs.isEmpty())
					return "0";
				if (exprs.size() == 1) {
					return exprs.get(0).getXpath();
				}
				return String.valueOf(exprs.size());
			}
		});
	}

	@Override
	protected Dialog createEntryDialog(XMLColorsEntry entry) {
		return new XMLColorsEntryDialog(getShell(), entry);
	}

	@Override
	protected XMLColorsEntry getDialogResult(Dialog dialog) {
		return ((XMLColorsEntryDialog) dialog).getResult();
	}
}