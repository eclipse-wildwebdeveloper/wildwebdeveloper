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
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences;

import static org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.XMLPreferenceServerConstants.XML_PREFERENCES_WORKSPACE_INDEX_ENABLED;
import static org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.XMLPreferenceServerConstants.XML_PREFERENCES_WORKSPACE_INDEX_EXCLUDE_DIRECTORIES;
import static org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.XMLPreferenceServerConstants.XML_PREFERENCES_WORKSPACE_INDEX_HEAD_LIMITS;

import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.jface.preference.BooleanFieldEditor;
import org.eclipse.jface.preference.FieldEditor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.preference.ListEditor;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.eclipse.wildwebdeveloper.xml.internal.Activator;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * Preference page for the XML workspace Bloom index settings.
 */
public class XMLWorkspaceIndexPreferencePage extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {

	public XMLWorkspaceIndexPreferencePage() {
		super(GRID);
	}

	@Override
	public void init(IWorkbench workbench) {
		setPreferenceStore(Activator.getDefault().getPreferenceStore());
		setDescription(Messages.XMLWorkspaceIndexPreferencePage_description);
	}

	@Override
	protected void createFieldEditors() {
		addField(new BooleanFieldEditor(
				XML_PREFERENCES_WORKSPACE_INDEX_ENABLED.preferenceId,
				Messages.XMLWorkspaceIndexPreferencePage_enabled,
				getFieldEditorParent()));

		addField(new ListEditor(
				XML_PREFERENCES_WORKSPACE_INDEX_EXCLUDE_DIRECTORIES.preferenceId,
				Messages.XMLWorkspaceIndexPreferencePage_excludeDirectories,
				getFieldEditorParent()) {
			@Override
			protected String createList(String[] items) {
				return String.join(",", items);
			}

			@Override
			protected String[] parseString(String stringList) {
				if (stringList == null || stringList.isBlank()) {
					return new String[0];
				}
				return stringList.split(",");
			}

			@Override
			protected String getNewInputObject() {
				InputDialog dlg = new InputDialog(
						getFieldEditorParent().getShell(),
						Messages.XMLWorkspaceIndexPreferencePage_excludeDirectories_inputTitle,
						Messages.XMLWorkspaceIndexPreferencePage_excludeDirectories_inputMessage,
						"", null);
				if (dlg.open() == Window.OK) {
					String val = dlg.getValue().trim();
					return val.isEmpty() ? null : val;
				}
				return null;
			}
		});

		addField(new HeadLimitsFieldEditor(
				XML_PREFERENCES_WORKSPACE_INDEX_HEAD_LIMITS.preferenceId,
				Messages.XMLWorkspaceIndexPreferencePage_headLimits,
				getFieldEditorParent()));
	}

	static class HeadLimitsFieldEditor extends FieldEditor {
		private TableViewer tableViewer;

		HeadLimitsFieldEditor(String name, String labelText, Composite parent) {
			super(name, labelText, parent);
		}

		@Override
		protected void createControl(Composite parent) {
			Composite composite = new Composite(parent, SWT.NONE);
			composite.setLayout(new GridLayout(2, false));
			composite.setLayoutData(new GridData(GridData.FILL_BOTH));

			Table table = new Table(composite, SWT.BORDER | SWT.FULL_SELECTION | SWT.MULTI);
			table.setHeaderVisible(true);
			table.setLinesVisible(true);
			GridData gd = new GridData(GridData.FILL_BOTH);
			gd.heightHint = 200;
			table.setLayoutData(gd);

			TableColumn patternCol = new TableColumn(table, SWT.NONE);
			patternCol.setText("Pattern (e.g. *.xml)");
			patternCol.setWidth(150);

			TableColumn limitCol = new TableColumn(table, SWT.NONE);
			limitCol.setText("Limit");
			limitCol.setWidth(100);

			tableViewer = new TableViewer(table);
			tableViewer.setContentProvider(ArrayContentProvider.getInstance());

			// Pattern column
			TableViewerColumn patternViewerCol = new TableViewerColumn(tableViewer, patternCol);
			patternViewerCol.setLabelProvider(new ColumnLabelProvider() {
				@Override
				public String getText(Object element) {
					if (element instanceof HeadLimit) {
						return ((HeadLimit) element).pattern;
					}
					return "";
				}
			});
			patternViewerCol.setEditingSupport(new EditingSupport(tableViewer) {
				@Override
				protected boolean canEdit(Object element) {
					return true;
				}

				@Override
				protected CellEditor getCellEditor(Object element) {
					return new TextCellEditor(tableViewer.getTable());
				}

				@Override
				protected Object getValue(Object element) {
					return ((HeadLimit) element).pattern;
				}

				@Override
				protected void setValue(Object element, Object value) {
					((HeadLimit) element).pattern = (String) value;
					tableViewer.refresh();
				}
			});

			// Limit column
			TableViewerColumn limitViewerCol = new TableViewerColumn(tableViewer, limitCol);
			limitViewerCol.setLabelProvider(new ColumnLabelProvider() {
				@Override
				public String getText(Object element) {
					if (element instanceof HeadLimit) {
						return String.valueOf(((HeadLimit) element).limit);
					}
					return "";
				}
			});
			limitViewerCol.setEditingSupport(new EditingSupport(tableViewer) {
				@Override
				protected boolean canEdit(Object element) {
					return true;
				}

				@Override
				protected CellEditor getCellEditor(Object element) {
					return new TextCellEditor(tableViewer.getTable());
				}

				@Override
				protected Object getValue(Object element) {
					return String.valueOf(((HeadLimit) element).limit);
				}

				@Override
				protected void setValue(Object element, Object value) {
					try {
						((HeadLimit) element).limit = Integer.parseInt((String) value);
						tableViewer.refresh();
					} catch (NumberFormatException e) {
						// Ignore invalid numbers
					}
				}
			});

			// Buttons
			Composite btnComposite = new Composite(composite, SWT.NONE);
			btnComposite.setLayout(new GridLayout(1, false));
			GridData btnGd = new GridData(GridData.VERTICAL_ALIGN_BEGINNING);
			btnComposite.setLayoutData(btnGd);

			Button addBtn = new Button(btnComposite, SWT.PUSH);
			addBtn.setText("&Add");
			addBtn.addListener(SWT.Selection, e -> {
				HeadLimit item = new HeadLimit("*.xml", 1000);
				tableViewer.add(item);
			});

			Button removeBtn = new Button(btnComposite, SWT.PUSH);
			removeBtn.setText("&Remove");
			removeBtn.addListener(SWT.Selection, e -> {
				tableViewer.getStructuredSelection().forEach(sel -> tableViewer.remove(sel));
			});
		}

		@Override
		public int getNumberOfControls() {
			return 2;
		}

		@Override
		protected void adjustForNumColumns(int numColumns) {
			// Not needed
		}

		@Override
		protected void doLoad() {
			String value = getPreferenceStore().getString(getPreferenceName());
			loadHeadLimits(value);
		}

		@Override
		protected void doLoadDefault() {
			String defaultValue = getPreferenceStore().getDefaultString(getPreferenceName());
			loadHeadLimits(defaultValue);
		}

		@Override
		protected void doStore() {
			HeadLimit[] items = (HeadLimit[]) tableViewer.getInput();
			if (items == null) {
				getPreferenceStore().setValue(getPreferenceName(), "");
				return;
			}
			JsonArray arr = new JsonArray();
			for (HeadLimit item : items) {
				JsonObject obj = new JsonObject();
				obj.addProperty("pattern", item.pattern);
				obj.addProperty("limit", item.limit);
				arr.add(obj);
			}
			getPreferenceStore().setValue(getPreferenceName(), arr.toString());
		}

		private void loadHeadLimits(String jsonString) {
			java.util.List<HeadLimit> items = new java.util.ArrayList<>();
			if (jsonString != null && !jsonString.isEmpty()) {
				try {
					/*JsonArray arr = new JsonArray(jsonString);
					for (int i = 0; i < arr.length(); i++) {
						JSONObject obj = arr.getJSONObject(i);
						items.add(new HeadLimit(
								obj.getString("pattern"),
								obj.getInt("limit")));
					}*/
				} catch (Exception e) {
					// Fallback to empty if JSON is invalid
				}
			}
			tableViewer.setInput(items.toArray(new HeadLimit[0]));
		}

		private static class HeadLimit {
			String pattern;
			int limit;

			HeadLimit(String pattern, int limit) {
				this.pattern = pattern;
				this.limit = limit;
			}
		}

		@Override
		protected void doFillIntoGrid(Composite arg0, int arg1) {
			// TODO Auto-generated method stub
			
		}
	}
}
