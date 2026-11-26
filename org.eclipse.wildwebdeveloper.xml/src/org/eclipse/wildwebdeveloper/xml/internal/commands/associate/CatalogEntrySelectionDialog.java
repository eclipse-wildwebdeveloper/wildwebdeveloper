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
package org.eclipse.wildwebdeveloper.xml.internal.commands.associate;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.RowLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.dialogs.FilteredItemsSelectionDialog;
import org.eclipse.wildwebdeveloper.xml.internal.Activator;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;

/**
 * Quick-open style dialog for selecting a bindable catalog entry.
 * Typing filters by identifier or catalog filename; grammar-type toggle buttons
 * (XSD / DTD / RNG / RNC) on the side narrow results further.
 */
public class CatalogEntrySelectionDialog extends FilteredItemsSelectionDialog {

	private static final String DIALOG_SETTINGS_ID = "CatalogEntrySelectionDialog"; //$NON-NLS-1$

	private static final String[] GRAMMAR_TYPES = { "xsd", "dtd", "rng", "rnc" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$

	private final List<BindableCatalogEntry> entries;

	/** Grammar types currently active as filters; empty means "show all". */
	private final Set<String> grammarTypeFilter = new HashSet<>();

	public CatalogEntrySelectionDialog(Shell shell, List<BindableCatalogEntry> entries) {
		super(shell);
		this.entries = entries != null ? entries : Collections.emptyList();
		setTitle(Messages.CatalogEntrySelectionDialog_title);
		setListLabelProvider(new CatalogEntryLabelProvider(this.entries));
		setDetailsLabelProvider(new DetailLabelProvider());
		setInitialPattern("**", FULL_SELECTION); //$NON-NLS-1$
	}

	@Override
	protected Control createExtendedContentArea(Composite parent) {
		Composite bar = new Composite(parent, SWT.NONE);
		RowLayout layout = new RowLayout(SWT.HORIZONTAL);
		layout.marginTop = 4;
		layout.marginBottom = 2;
		layout.spacing = 4;
		layout.center = true;
		bar.setLayout(layout);

		Label label = new Label(bar, SWT.NONE);
		label.setText(Messages.CatalogEntrySelectionDialog_typeFilter_label);

		for (String type : GRAMMAR_TYPES) {
			Button btn = new Button(bar, SWT.TOGGLE);
			btn.setText(type.toUpperCase());
			btn.addSelectionListener(new SelectionAdapter() {
				@Override
				public void widgetSelected(SelectionEvent e) {
					if (btn.getSelection()) {
						grammarTypeFilter.add(type);
					} else {
						grammarTypeFilter.remove(type);
					}
					scheduleRefresh();
				}
			});
		}
		return bar;
	}

	@Override
	protected IDialogSettings getDialogSettings() {
		IDialogSettings settings = Activator.getDefault().getDialogSettings();
		IDialogSettings section = settings.getSection(DIALOG_SETTINGS_ID);
		if (section == null) {
			section = settings.addNewSection(DIALOG_SETTINGS_ID);
		}
		return section;
	}

	@Override
	protected IStatus validateItem(Object item) {
		return Status.OK_STATUS;
	}

	@Override
	protected ItemsFilter createFilter() {
		return new ItemsFilter() {
			@Override
			public boolean matchItem(Object item) {
				if (item instanceof BindableCatalogEntry entry) {
					if (!grammarTypeFilter.isEmpty()
							&& !grammarTypeFilter.contains(entry.grammarType)) {
						return false;
					}
					if (isEmptyPattern()) {
						return true;
					}
					return matches(entry.identifier)
							|| matches(catalogFileName(entry.catalogURI));
				}
				return false;
			}

			@Override
			public boolean isConsistentItem(Object item) {
				return item instanceof BindableCatalogEntry;
			}
		};
	}

	@Override
	@SuppressWarnings("rawtypes")
	protected Comparator getItemsComparator() {
		return Comparator.comparing((BindableCatalogEntry e) -> e.identifier, String.CASE_INSENSITIVE_ORDER);
	}

	@Override
	protected void fillContentProvider(AbstractContentProvider contentProvider, ItemsFilter itemsFilter,
			IProgressMonitor progressMonitor) throws CoreException {
		progressMonitor.beginTask(null, entries.size());
		for (BindableCatalogEntry entry : entries) {
			contentProvider.add(entry, itemsFilter);
			progressMonitor.worked(1);
		}
		progressMonitor.done();
	}

	@Override
	public String getElementName(Object item) {
		if (item instanceof BindableCatalogEntry entry) {
			return entry.identifier;
		}
		return ""; //$NON-NLS-1$
	}

	/** Returns the entry the user selected, or {@code null} if cancelled. */
	public BindableCatalogEntry getSelectedEntry() {
		Object[] result = getResult();
		if (result != null && result.length > 0 && result[0] instanceof BindableCatalogEntry entry) {
			return entry;
		}
		return null;
	}

	static String catalogFileName(String uri) {
		if (uri == null || uri.isEmpty()) {
			return ""; //$NON-NLS-1$
		}
		int slash = Math.max(uri.lastIndexOf('/'), uri.lastIndexOf('\\'));
		return slash >= 0 ? uri.substring(slash + 1) : uri;
	}

	/** Shows the catalog filename and resolved target URI in the details pane. */
	private static final class DetailLabelProvider extends LabelProvider {
		@Override
		public String getText(Object element) {
			if (element instanceof BindableCatalogEntry entry) {
				String catalog = catalogFileName(entry.catalogURI);
				String target = entry.targetURI != null ? entry.targetURI : ""; //$NON-NLS-1$
				return catalog.isEmpty() ? target : catalog + " — " + target; //$NON-NLS-1$
			}
			return ""; //$NON-NLS-1$
		}
	}
}
