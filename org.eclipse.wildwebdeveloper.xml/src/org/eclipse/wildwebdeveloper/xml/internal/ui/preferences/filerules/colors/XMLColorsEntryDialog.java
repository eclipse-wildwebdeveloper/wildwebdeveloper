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

import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.jface.dialogs.IInputValidator;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.TableLayout;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;
import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.AbstractDocumentMatcherEntryDialog;
import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.colors.XMLColorsEntry.XMLColorsExpression;

/**
 * Dialog to add or edit a single xml.colors entry (DocumentMatcher + XPath
 * expressions).
 */
public class XMLColorsEntryDialog extends AbstractDocumentMatcherEntryDialog<XMLColorsEntry, String> {

	public XMLColorsEntryDialog(Shell parentShell, XMLColorsEntry entry) {
		super(parentShell, entry);
	}

	@Override
	protected String getAddTitle() {
		return Messages.XMLColorsEntryDialog_title_add;
	}

	@Override
	protected String getEditTitle() {
		return Messages.XMLColorsEntryDialog_title_edit;
	}

	@Override
	protected String getMatcherGroupTitle() {
		return Messages.XMLColorsEntryDialog_matcher_group;
	}

	@Override
	protected String getExpressionsGroupTitle() {
		return Messages.XMLColorsEntryDialog_expressions_group;
	}

	@Override
	protected String getPatternRequiredError() {
		return Messages.XMLColorsEntryDialog_error_pattern_required;
	}

	@Override
	protected String getExpressionRequiredError() {
		return Messages.XMLColorsEntryDialog_error_expression_required;
	}

	@Override
	protected void createExpressionColumns(TableViewer viewer, TableLayout tableLayout) {
		TableViewerColumn xpathCol = new TableViewerColumn(viewer, SWT.NONE);
		xpathCol.getColumn().setText(Messages.XMLColorsEntryDialog_column_xpath);
		tableLayout.addColumnData(new ColumnWeightData(100, 200, true));
		xpathCol.setLabelProvider(new ColumnLabelProvider());
	}

	@Override
	protected Object createExpressionDialog(String expression) {
		return new InputDialog(getShell(), //
				Messages.XMLColorsEntryDialog_input_xpath_title, //
				Messages.XMLColorsEntryDialog_input_xpath_message, //
				expression != null ? expression : "", xpathValidator());
	}

	@Override
	protected int openDialog(Object dialog) {
		return ((InputDialog) dialog).open();
	}

	@Override
	protected String getDialogResult(Object dialog) {
		return ((InputDialog) dialog).getValue().trim();
	}

	@Override
	protected List<String> getExpressionsFromEntry(XMLColorsEntry entry) {
		if (entry.getExpressions() == null) {
			return null;
		}
		return entry.getExpressions().stream().map(XMLColorsExpression::getXpath).collect(Collectors.toList());
	}

	@Override
	protected void setExpressionsToEntry(XMLColorsEntry entry, List<String> expressions) {
		List<XMLColorsExpression> expList = expressions.stream().map(XMLColorsExpression::new)
				.collect(Collectors.toList());
		entry.setExpressions(expList);
	}

	@Override
	protected XMLColorsEntry createEntry() {
		return new XMLColorsEntry();
	}

	@Override
	protected void loadDefaultValues() {
		super.loadDefaultValues();
	}

	private IInputValidator xpathValidator() {
		return value -> (value == null || value.trim().isEmpty())
				? Messages.XMLColorsEntryDialog_error_expression_required
				: null;
	}
}