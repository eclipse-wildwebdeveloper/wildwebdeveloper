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
import java.util.Collection;
import java.util.List;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.TableLayout;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.eclipse.wildwebdeveloper.xml.internal.Activator;
import org.eclipse.wildwebdeveloper.xml.internal.JsonUtils;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;

/**
 * Abstract base class for preference pages that manage lists of
 * DocumentMatcherEntry items.
 * 
 * @param <T> the type of DocumentMatcherEntry
 */
public abstract class AbstractDocumentMatcherPreferencePage<T extends DocumentMatcherEntry> extends PreferencePage
		implements IWorkbenchPreferencePage {

	private final List<T> entries = new ArrayList<>();
	private TableViewer viewer;
	private Button editButton;
	private Button removeButton;

	@Override
	public void init(IWorkbench workbench) {
		setPreferenceStore(Activator.getDefault().getPreferenceStore());
	}

	@Override
	protected Control createContents(Composite parent) {
		Composite composite = new Composite(parent, SWT.NONE);
		composite.setLayout(new GridLayout(1, false));
		composite.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		Label description = new Label(composite, SWT.WRAP);
		description.setText(getDescription());
		description.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		Group group = new Group(composite, SWT.NONE);
		group.setText(getGroupTitle());
		group.setLayout(new GridLayout(2, false));
		group.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		viewer = new TableViewer(group, SWT.BORDER | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
		viewer.getTable().setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		viewer.getTable().setHeaderVisible(true);
		viewer.getTable().setLinesVisible(true);

		TableLayout tableLayout = new TableLayout();
		viewer.getTable().setLayout(tableLayout);

		// Pattern column (common to all)
		TableViewerColumn patternCol = new TableViewerColumn(viewer, SWT.NONE);
		patternCol.getColumn().setText(Messages.XMLColorsPreferencePage_column_pattern);
		tableLayout.addColumnData(new ColumnWeightData(30, 100, true));
		patternCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				@SuppressWarnings("unchecked")
				T entry = (T) element;
				return entry.getPattern() != null ? entry.getPattern() : "";
			}
		});

		// Matchers column (common to all)
		TableViewerColumn matchersCol = new TableViewerColumn(viewer, SWT.NONE);
		matchersCol.getColumn().setText("Matchers");
		tableLayout.addColumnData(new ColumnWeightData(40, 150, true));
		matchersCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				@SuppressWarnings("unchecked")
				T entry = (T) element;
				return formatMatchers(entry);
			}
		});

		// Additional columns (specific to subclass)
		createAdditionalColumns(viewer, tableLayout);

		viewer.setContentProvider(ArrayContentProvider.getInstance());
		viewer.setInput(entries);
		viewer.addSelectionChangedListener(e -> updateButtons());
		viewer.addDoubleClickListener(e -> editEntry());

		// Buttons
		Composite btnComposite = new Composite(group, SWT.NONE);
		btnComposite.setLayout(new GridLayout(1, false));
		btnComposite.setLayoutData(new GridData(SWT.FILL, SWT.TOP, false, false));

		Button addButton = new Button(btnComposite, SWT.PUSH);
		addButton.setText(Messages.Add_button);
		addButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		addButton.addSelectionListener(widgetSelectedAdapter(e -> addEntry()));

		editButton = new Button(btnComposite, SWT.PUSH);
		editButton.setText(Messages.XMLColorsEntryDialog_edit_button);
		editButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		editButton.setEnabled(false);
		editButton.addSelectionListener(widgetSelectedAdapter(e -> editEntry()));

		removeButton = new Button(btnComposite, SWT.PUSH);
		removeButton.setText(Messages.Remove_button);
		removeButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		removeButton.setEnabled(false);
		removeButton.addSelectionListener(widgetSelectedAdapter(e -> removeEntry()));

		loadFromStore();

		return composite;
	}

	private void loadFromStore() {
		entries.clear();
		entries.addAll(JsonUtils.getList(getPreferenceStore(), getPreferenceKey(), getEntryClass()));
		if (viewer != null) {
			viewer.refresh();
		}
	}

	private void addEntry() {
		Dialog dialog = createEntryDialog(null);
		if (dialog.open() == Window.OK) {
			entries.add(getDialogResult(dialog));
			viewer.refresh();
		}
	}

	private void editEntry() {
		int idx = viewer.getTable().getSelectionIndex();
		if (idx < 0)
			return;
		T entry = entries.get(idx);
		Dialog dialog = createEntryDialog(entry);
		if (dialog.open() == Window.OK) {
			entries.set(idx, getDialogResult(dialog));
			viewer.refresh();
		}
	}

	private void removeEntry() {
		int idx = viewer.getTable().getSelectionIndex();
		if (idx >= 0) {
			entries.remove(idx);
			viewer.refresh();
		}
	}

	private void updateButtons() {
		boolean hasSelection = !viewer.getStructuredSelection().isEmpty();
		editButton.setEnabled(hasSelection);
		removeButton.setEnabled(hasSelection);
	}

	@Override
	public boolean performOk() {
		JsonUtils.setValue(getPreferenceStore(), getPreferenceKey(), entries);
		return super.performOk();
	}

	@Override
	protected void performDefaults() {
		entries.clear();
		entries.addAll(getDefaultEntries());
		viewer.refresh();
		super.performDefaults();
	}

	protected abstract Collection<? extends T> getDefaultEntries();

	// Abstract methods to be implemented by subclasses

	/**
	 * @return the title for the entries group
	 */
	protected abstract String getGroupTitle();

	/**
	 * @return the preference key for storing entries
	 */
	protected abstract String getPreferenceKey();

	/**
	 * @return the class of the entry type
	 */
	protected abstract Class<T> getEntryClass();

	/**
	 * Create additional table columns specific to the entry type.
	 * 
	 * @param viewer      the table viewer
	 * @param tableLayout the table layout
	 */
	protected abstract void createAdditionalColumns(TableViewer viewer, TableLayout tableLayout);

	/**
	 * Create a dialog for adding or editing an entry.
	 * 
	 * @param entry the entry to edit, or null for adding a new entry
	 * @return the dialog
	 */
	protected abstract Dialog createEntryDialog(T entry);

	/**
	 * Get the result from the dialog after it has been closed with OK.
	 * 
	 * @param dialog the dialog
	 * @return the entry result
	 */
	protected abstract T getDialogResult(Dialog dialog);

	/**
	 * @return the weight for the pattern column (default 50)
	 */
	protected int getPatternColumnWeight() {
		return 50;
	}

	/**
	 * @return the minimum width for the pattern column (default 120)
	 */
	protected int getPatternColumnMinWidth() {
		return 120;
	}

	/**
	 * Format the matchers (namespace, root, publicId, etc.) into a readable string.
	 * 
	 * @param entry the entry
	 * @return formatted string showing all non-empty matchers
	 */
	private String formatMatchers(T entry) {
		List<String> parts = new ArrayList<>();
		
		if (entry.getNamespaceURI() != null && !entry.getNamespaceURI().isEmpty()) {
			parts.add("ns:" + String.join(", ", entry.getNamespaceURI()));
		}
		if (entry.getRootElement() != null && !entry.getRootElement().isEmpty()) {
			parts.add("root:" + String.join(", ", entry.getRootElement()));
		}
		if (entry.getPublicId() != null && !entry.getPublicId().isEmpty()) {
			parts.add("public:" + String.join(", ", entry.getPublicId()));
		}
		if (entry.getSystemId() != null && !entry.getSystemId().isEmpty()) {
			parts.add("system:" + String.join(", ", entry.getSystemId()));
		}
		if (entry.getGrammarURI() != null && !entry.getGrammarURI().isEmpty()) {
			parts.add("grammar:" + String.join(", ", entry.getGrammarURI()));
		}
		
		return parts.isEmpty() ? "" : String.join(" | ", parts);
	}
}
