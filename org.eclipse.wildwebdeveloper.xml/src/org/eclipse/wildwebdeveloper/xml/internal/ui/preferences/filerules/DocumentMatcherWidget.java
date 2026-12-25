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

import static org.eclipse.swt.events.SelectionListener.widgetSelectedAdapter;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.TableLayout;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;

/**
 * SWT composite that exposes the DocumentMatcher fields (pattern, namespaceURI,
 * rootElement, publicId, systemId, grammarURI). Reused by both
 * XMLColorsEntryDialog and XMLReferencesEntryDialog.
 * 
 * Pattern is a single-line text field (String).
 * Other fields are displayed in a single table with Type and Value columns.
 * Value column is editable inline.
 */
public class DocumentMatcherWidget extends Composite {

	private final Text patternText;
	private final TableViewer matchersViewer;
	private final List<MatcherEntry> matchers = new ArrayList<>();
	
	private Button removeButton;

	public DocumentMatcherWidget(Composite parent, int style) {
		super(parent, style);
		setLayout(new GridLayout(1, false));

		// Pattern field (single-line text)
		Composite patternComposite = new Composite(this, SWT.NONE);
		patternComposite.setLayout(new GridLayout(2, false));
		patternComposite.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		Label patternLabel = new Label(patternComposite, SWT.NONE);
		patternLabel.setText(Messages.DocumentMatcherWidget_pattern);
		patternLabel.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));

		patternText = new Text(patternComposite, SWT.BORDER | SWT.SINGLE);
		patternText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		// Matchers table
		Label matchersLabel = new Label(this, SWT.NONE);
		matchersLabel.setText("Document Matchers:");
		matchersLabel.setLayoutData(new GridData(SWT.LEFT, SWT.TOP, false, false));

		Composite tableComposite = new Composite(this, SWT.NONE);
		tableComposite.setLayout(new GridLayout(2, false));
		tableComposite.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		matchersViewer = new TableViewer(tableComposite, 
				SWT.BORDER | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
		GridData tableData = new GridData(SWT.FILL, SWT.FILL, true, true);
		tableData.heightHint = 150;
		matchersViewer.getTable().setLayoutData(tableData);
		matchersViewer.getTable().setHeaderVisible(true);
		matchersViewer.getTable().setLinesVisible(true);

		TableLayout tableLayout = new TableLayout();
		matchersViewer.getTable().setLayout(tableLayout);

		// Type column
		TableViewerColumn typeCol = new TableViewerColumn(matchersViewer, SWT.NONE);
		typeCol.getColumn().setText("Type");
		tableLayout.addColumnData(new ColumnWeightData(30, 100, true));
		typeCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				MatcherEntry entry = (MatcherEntry) element;
				return entry.getType() != null ? entry.getType().getLabel() : "";
			}
		});

		// Value column (editable)
		TableViewerColumn valueCol = new TableViewerColumn(matchersViewer, SWT.NONE);
		valueCol.getColumn().setText("Value");
		tableLayout.addColumnData(new ColumnWeightData(70, 200, true));
		valueCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				MatcherEntry entry = (MatcherEntry) element;
				return entry.getValue() != null ? entry.getValue() : "";
			}
		});
		valueCol.setEditingSupport(new EditingSupport(matchersViewer) {
			@Override
			protected CellEditor getCellEditor(Object element) {
				return new TextCellEditor(matchersViewer.getTable());
			}

			@Override
			protected boolean canEdit(Object element) {
				return true;
			}

			@Override
			protected Object getValue(Object element) {
				MatcherEntry entry = (MatcherEntry) element;
				return entry.getValue() != null ? entry.getValue() : "";
			}

			@Override
			protected void setValue(Object element, Object value) {
				MatcherEntry entry = (MatcherEntry) element;
				entry.setValue(value != null ? value.toString() : "");
				matchersViewer.refresh(entry);
			}
		});

		matchersViewer.setContentProvider(ArrayContentProvider.getInstance());
		matchersViewer.setInput(matchers);
		matchersViewer.addSelectionChangedListener(e -> updateButtons());

		// Buttons
		Composite buttonComposite = new Composite(tableComposite, SWT.NONE);
		buttonComposite.setLayout(new GridLayout(1, false));
		buttonComposite.setLayoutData(new GridData(SWT.FILL, SWT.TOP, false, false));

		Button addButton = new Button(buttonComposite, SWT.PUSH);
		addButton.setText(Messages.Add_button);
		addButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		addButton.addSelectionListener(widgetSelectedAdapter(e -> addMatcher()));

		removeButton = new Button(buttonComposite, SWT.PUSH);
		removeButton.setText(Messages.Remove_button);
		removeButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		removeButton.setEnabled(false);
		removeButton.addSelectionListener(widgetSelectedAdapter(e -> removeMatcher()));
	}

	private void addMatcher() {
		MatcherEntryDialog dialog = new MatcherEntryDialog(getShell(), null);
		if (dialog.open() == Window.OK) {
			MatcherEntry entry = dialog.getResult();
			if (entry != null) {
				matchers.add(entry);
				matchersViewer.refresh();
				notifyMatchersChanged();
			}
		}
	}

	private void removeMatcher() {
		IStructuredSelection sel = matchersViewer.getStructuredSelection();
		if (!sel.isEmpty()) {
			matchers.remove(sel.getFirstElement());
			matchersViewer.refresh();
			notifyMatchersChanged();
		}
	}

	private void updateButtons() {
		boolean hasSelection = !matchersViewer.getStructuredSelection().isEmpty();
		removeButton.setEnabled(hasSelection);
	}

	private Runnable matchersChangedListener;

	public void setMatchersChangedListener(Runnable listener) {
		this.matchersChangedListener = listener;
	}

	private void notifyMatchersChanged() {
		if (matchersChangedListener != null) {
			matchersChangedListener.run();
		}
	}

	public Text getPatternText() {
		return patternText;
	}

	public String getPattern() {
		return patternText.getText().trim();
	}

	public void setPattern(String v) {
		patternText.setText(v != null ? v : "");
	}

	public List<String> getNamespaceURI() {
		return matchers.stream()
				.filter(e -> e.getType() == MatcherType.NAMESPACE_URI)
				.map(MatcherEntry::getValue)
				.collect(Collectors.toList());
	}

	public void setNamespaceURI(List<String> values) {
		if (values != null) {
			for (String value : values) {
				matchers.add(new MatcherEntry(MatcherType.NAMESPACE_URI, value));
			}
		}
		matchersViewer.refresh();
	}

	public List<String> getRootElement() {
		return matchers.stream()
				.filter(e -> e.getType() == MatcherType.ROOT_ELEMENT)
				.map(MatcherEntry::getValue)
				.collect(Collectors.toList());
	}

	public void setRootElement(List<String> values) {
		if (values != null) {
			for (String value : values) {
				matchers.add(new MatcherEntry(MatcherType.ROOT_ELEMENT, value));
			}
		}
		matchersViewer.refresh();
	}

	public List<String> getPublicId() {
		return matchers.stream()
				.filter(e -> e.getType() == MatcherType.PUBLIC_ID)
				.map(MatcherEntry::getValue)
				.collect(Collectors.toList());
	}

	public void setPublicId(List<String> values) {
		if (values != null) {
			for (String value : values) {
				matchers.add(new MatcherEntry(MatcherType.PUBLIC_ID, value));
			}
		}
		matchersViewer.refresh();
	}

	public List<String> getSystemId() {
		return matchers.stream()
				.filter(e -> e.getType() == MatcherType.SYSTEM_ID)
				.map(MatcherEntry::getValue)
				.collect(Collectors.toList());
	}

	public void setSystemId(List<String> values) {
		if (values != null) {
			for (String value : values) {
				matchers.add(new MatcherEntry(MatcherType.SYSTEM_ID, value));
			}
		}
		matchersViewer.refresh();
	}

	public List<String> getGrammarURI() {
		return matchers.stream()
				.filter(e -> e.getType() == MatcherType.GRAMMAR_URI)
				.map(MatcherEntry::getValue)
				.collect(Collectors.toList());
	}

	public void setGrammarURI(List<String> values) {
		if (values != null) {
			for (String value : values) {
				matchers.add(new MatcherEntry(MatcherType.GRAMMAR_URI, value));
			}
		}
		matchersViewer.refresh();
	}

}
