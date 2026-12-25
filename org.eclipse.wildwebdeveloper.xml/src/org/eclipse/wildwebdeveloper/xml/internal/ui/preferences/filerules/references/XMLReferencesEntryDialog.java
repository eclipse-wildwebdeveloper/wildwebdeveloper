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

import java.util.List;

import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.TableLayout;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;
import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.AbstractDocumentMatcherEntryDialog;
import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.references.XMLReferencesEntry.XMLReferenceExpression;

/**
 * Dialog to add or edit a single xml.references entry (DocumentMatcher +
 * reference expressions).
 */
public class XMLReferencesEntryDialog
		extends AbstractDocumentMatcherEntryDialog<XMLReferencesEntry, XMLReferenceExpression> {

	public XMLReferencesEntryDialog(Shell parentShell, XMLReferencesEntry entry) {
		super(parentShell, entry);
	}

	@Override
	protected String getAddTitle() {
		return Messages.XMLReferencesEntryDialog_title_add;
	}

	@Override
	protected String getEditTitle() {
		return Messages.XMLReferencesEntryDialog_title_edit;
	}

	@Override
	protected String getMatcherGroupTitle() {
		return Messages.XMLReferencesEntryDialog_matcher_group;
	}

	@Override
	protected String getExpressionsGroupTitle() {
		return Messages.XMLReferencesEntryDialog_expressions_group;
	}

	@Override
	protected String getPatternRequiredError() {
		return Messages.XMLReferencesEntryDialog_error_pattern_required;
	}

	@Override
	protected String getExpressionRequiredError() {
		return Messages.XMLReferencesEntryDialog_error_expression_required;
	}

	@Override
	protected void createExpressionColumns(TableViewer viewer, TableLayout tableLayout) {
		TableViewerColumn fromCol = new TableViewerColumn(viewer, SWT.NONE);
		fromCol.getColumn().setText(Messages.XMLReferencesEntryDialog_column_from);
		tableLayout.addColumnData(new ColumnWeightData(30, 80, true));
		fromCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				XMLReferenceExpression expr = (XMLReferenceExpression) element;
				return expr.getFrom() != null ? expr.getFrom() : "";
			}
		});

		TableViewerColumn toCol = new TableViewerColumn(viewer, SWT.NONE);
		toCol.getColumn().setText(Messages.XMLReferencesEntryDialog_column_to);
		tableLayout.addColumnData(new ColumnWeightData(30, 80, true));
		toCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				XMLReferenceExpression expr = (XMLReferenceExpression) element;
				return expr.getTo() != null ? expr.getTo() : "";
			}
		});

		TableViewerColumn prefixCol = new TableViewerColumn(viewer, SWT.NONE);
		prefixCol.getColumn().setText(Messages.XMLReferencesEntryDialog_column_prefix);
		tableLayout.addColumnData(new ColumnWeightData(20, 60, true));
		prefixCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				XMLReferenceExpression expr = (XMLReferenceExpression) element;
				return expr.getPrefix() != null ? expr.getPrefix() : "";
			}
		});

		TableViewerColumn multipleCol = new TableViewerColumn(viewer, SWT.NONE);
		multipleCol.getColumn().setText(Messages.XMLReferencesEntryDialog_column_multiple);
		tableLayout.addColumnData(new ColumnWeightData(20, 60, true));
		multipleCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				XMLReferenceExpression expr = (XMLReferenceExpression) element;
				return (expr.getMultiple() != null && expr.getMultiple()) ? "true" : "false";
			}
		});
	}

	@Override
	protected Object createExpressionDialog(XMLReferenceExpression expression) {
		return new XMLReferenceExpressionDialog(getShell(), expression);
	}

	@Override
	protected int openDialog(Object dialog) {
		return ((XMLReferenceExpressionDialog) dialog).open();
	}

	@Override
	protected XMLReferenceExpression getDialogResult(Object dialog) {
		return ((XMLReferenceExpressionDialog) dialog).getResult();
	}

	@Override
	protected List<XMLReferenceExpression> getExpressionsFromEntry(XMLReferencesEntry entry) {
		return entry.getExpressions();
	}

	@Override
	protected void setExpressionsToEntry(XMLReferencesEntry entry, List<XMLReferenceExpression> expressions) {
		entry.setExpressions(expressions);
	}

	@Override
	protected XMLReferencesEntry createEntry() {
		return new XMLReferencesEntry();
	}

	@Override
	protected void loadDefaultValues() {
		super.loadDefaultValues();
	}

	@Override
	protected void loadMatcherFromEntry(XMLReferencesEntry entry) {
		super.loadMatcherFromEntry(entry);
		if (matcherWidget instanceof XMLReferencesMatcherWidget) {
			((XMLReferencesMatcherWidget) matcherWidget).setPrefix(entry.getPrefix());
		}
	}

	@Override
	protected void saveMatcherToEntry(XMLReferencesEntry entry) {
		super.saveMatcherToEntry(entry);
		if (matcherWidget instanceof XMLReferencesMatcherWidget) {
			entry.setPrefix(((XMLReferencesMatcherWidget) matcherWidget).getPrefix());
		}
	}

	@Override
	protected XMLReferencesMatcherWidget createMatcherWidget(Composite parent) {
		return new XMLReferencesMatcherWidget(parent, SWT.NONE);
	}
}