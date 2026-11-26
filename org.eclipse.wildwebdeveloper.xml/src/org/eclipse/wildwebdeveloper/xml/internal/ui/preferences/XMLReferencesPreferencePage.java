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

import static org.eclipse.swt.events.SelectionListener.widgetSelectedAdapter;
import static org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.XMLPreferenceServerConstants.XML_PREFERENCES_REFERENCES;

import java.util.ArrayList;
import java.util.List;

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
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Preference page for xml.references — specifies cross-element references via XPath from/to expressions.
 */
public class XMLReferencesPreferencePage extends PreferencePage implements IWorkbenchPreferencePage {

	private final List<JsonObject> entries = new ArrayList<>();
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
		description.setText(Messages.XMLReferencesPreferencePage_description);
		description.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		Group group = new Group(composite, SWT.NONE);
		group.setText(Messages.XMLReferencesPreferencePage_entries);
		group.setLayout(new GridLayout(2, false));
		group.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		viewer = new TableViewer(group, SWT.BORDER | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
		viewer.getTable().setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		viewer.getTable().setHeaderVisible(true);
		viewer.getTable().setLinesVisible(true);

		TableLayout tableLayout = new TableLayout();
		viewer.getTable().setLayout(tableLayout);

		TableViewerColumn patternCol = new TableViewerColumn(viewer, SWT.NONE);
		patternCol.getColumn().setText(Messages.XMLReferencesPreferencePage_column_pattern);
		tableLayout.addColumnData(new ColumnWeightData(50, 120, true));
		patternCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				JsonObject obj = (JsonObject) element;
				return obj.has("pattern") ? obj.get("pattern").getAsString() : ""; //$NON-NLS-1$ //$NON-NLS-2$
			}
		});

		TableViewerColumn expressionsCol = new TableViewerColumn(viewer, SWT.NONE);
		expressionsCol.getColumn().setText(Messages.XMLReferencesPreferencePage_column_expressions);
		tableLayout.addColumnData(new ColumnWeightData(50, 120, true));
		expressionsCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				JsonObject obj = (JsonObject) element;
				if (!obj.has("expressions")) return "0"; //$NON-NLS-1$
				JsonArray arr = obj.getAsJsonArray("expressions"); //$NON-NLS-1$
				if (arr.size() == 1) {
					JsonObject expr = arr.get(0).getAsJsonObject();
					String from = expr.has("from") ? expr.get("from").getAsString() : ""; //$NON-NLS-1$ //$NON-NLS-2$
					String to = expr.has("to") ? expr.get("to").getAsString() : ""; //$NON-NLS-1$ //$NON-NLS-2$
					return from + " → " + to; //$NON-NLS-1$
				}
				return String.valueOf(arr.size()) + " expressions"; //$NON-NLS-1$
			}
		});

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
		String json = getPreferenceStore().getString(XML_PREFERENCES_REFERENCES.preferenceId);
		if (json != null && !json.isBlank() && !json.equals("[]")) { //$NON-NLS-1$
			try {
				JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
				for (JsonElement el : arr) {
					entries.add(el.getAsJsonObject());
				}
			} catch (Exception e) {
				// ignore malformed JSON
			}
		}
		if (viewer != null) {
			viewer.refresh();
		}
	}

	private void addEntry() {
		XMLReferencesEntryDialog dialog = new XMLReferencesEntryDialog(getShell(), null);
		if (dialog.open() == Window.OK) {
			entries.add(dialog.getResult());
			viewer.refresh();
		}
	}

	private void editEntry() {
		IStructuredSelection sel = viewer.getStructuredSelection();
		if (sel.isEmpty()) return;
		JsonObject entry = (JsonObject) sel.getFirstElement();
		int idx = entries.indexOf(entry);
		XMLReferencesEntryDialog dialog = new XMLReferencesEntryDialog(getShell(), entry);
		if (dialog.open() == Window.OK) {
			entries.set(idx, dialog.getResult());
			viewer.refresh();
		}
	}

	private void removeEntry() {
		IStructuredSelection sel = viewer.getStructuredSelection();
		if (!sel.isEmpty()) {
			entries.remove(sel.getFirstElement());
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
		JsonArray arr = new JsonArray();
		entries.forEach(arr::add);
		getPreferenceStore().setValue(XML_PREFERENCES_REFERENCES.preferenceId, new Gson().toJson(arr));
		return super.performOk();
	}

	@Override
	protected void performDefaults() {
		entries.clear();
		viewer.refresh();
		super.performDefaults();
	}
}
