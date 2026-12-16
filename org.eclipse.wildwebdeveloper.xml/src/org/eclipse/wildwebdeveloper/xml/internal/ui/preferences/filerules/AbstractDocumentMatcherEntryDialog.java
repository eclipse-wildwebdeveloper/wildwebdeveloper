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

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.TableLayout;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;

/**
 * Abstract base class for dialogs that edit DocumentMatcherEntry items with
 * expressions.
 * 
 * @param <T> the type of DocumentMatcherEntry
 * @param <E> the type of expression
 */
public abstract class AbstractDocumentMatcherEntryDialog<T extends DocumentMatcherEntry, E> extends TitleAreaDialog {

	private final T initialEntry;
	private T result;

	protected DocumentMatcherWidget matcherWidget;
	protected TableViewer expressionsViewer;
	protected final List<E> expressions = new ArrayList<>();

	private Button editButton;
	private Button removeButton;

	public AbstractDocumentMatcherEntryDialog(Shell parentShell, T entry) {
		super(parentShell);
		this.initialEntry = entry;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	@Override
	public void create() {
		super.create();
		String title = initialEntry == null ? getAddTitle() : getEditTitle();
		setTitle(title);
		getShell().setText(title);
		validate();
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		Composite container = new Composite(area, SWT.NONE);
		container.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		container.setLayout(new GridLayout(1, false));

		// Document Matcher group
		Group matcherGroup = new Group(container, SWT.NONE);
		matcherGroup.setText(getMatcherGroupTitle());
		matcherGroup.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		matcherGroup.setLayout(new GridLayout(1, false));

		matcherWidget = createMatcherWidget(matcherGroup);
		matcherWidget.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		matcherWidget.getPatternText().addModifyListener(e -> validate());
		matcherWidget.setMatchersChangedListener(() -> validate());

		// Expressions group
		Group expressionsGroup = new Group(container, SWT.NONE);
		expressionsGroup.setText(getExpressionsGroupTitle());
		expressionsGroup.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		expressionsGroup.setLayout(new GridLayout(2, false));

		expressionsViewer = new TableViewer(expressionsGroup,
				SWT.BORDER | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
		expressionsViewer.getTable().setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		expressionsViewer.getTable().setHeaderVisible(true);
		expressionsViewer.getTable().setLinesVisible(true);

		TableLayout tableLayout = new TableLayout();
		expressionsViewer.getTable().setLayout(tableLayout);

		// Create expression-specific columns
		createExpressionColumns(expressionsViewer, tableLayout);

		expressionsViewer.setContentProvider(ArrayContentProvider.getInstance());
		expressionsViewer.setInput(expressions);
		expressionsViewer.addSelectionChangedListener(e -> updateButtons());
		expressionsViewer.addDoubleClickListener(e -> editExpression());

		// Buttons
		Composite btnComposite = new Composite(expressionsGroup, SWT.NONE);
		btnComposite.setLayout(new GridLayout(1, false));
		btnComposite.setLayoutData(new GridData(SWT.FILL, SWT.TOP, false, false));

		Button addButton = new Button(btnComposite, SWT.PUSH);
		addButton.setText(Messages.Add_button);
		addButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		addButton.addSelectionListener(widgetSelectedAdapter(e -> addExpression()));

		editButton = new Button(btnComposite, SWT.PUSH);
		editButton.setText(Messages.XMLColorsEntryDialog_edit_button);
		editButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		editButton.setEnabled(false);
		editButton.addSelectionListener(widgetSelectedAdapter(e -> editExpression()));

		removeButton = new Button(btnComposite, SWT.PUSH);
		removeButton.setText(Messages.Remove_button);
		removeButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		removeButton.setEnabled(false);
		removeButton.addSelectionListener(widgetSelectedAdapter(e -> removeExpression()));

		// Load initial data
		if (initialEntry != null) {
			loadMatcherFromEntry(initialEntry);
			List<E> initialExpressions = getExpressionsFromEntry(initialEntry);
			if (initialExpressions != null) {
				expressions.addAll(initialExpressions);
				expressionsViewer.refresh();
			}
		} else {
			// Load default values for new entries
			loadDefaultValues();
		}

		return area;
	}

	private void addExpression() {
		Object dialog = createExpressionDialog(null);
		if (openDialog(dialog) == Window.OK) {
			expressions.add(getDialogResult(dialog));
			expressionsViewer.refresh();
			validate();
		}
	}

	private void editExpression() {
		IStructuredSelection sel = expressionsViewer.getStructuredSelection();
		if (sel.isEmpty())
			return;
		@SuppressWarnings("unchecked")
		E current = (E) sel.getFirstElement();
		int idx = expressions.indexOf(current);
		Object dialog = createExpressionDialog(current);
		if (openDialog(dialog) == Window.OK) {
			expressions.set(idx, getDialogResult(dialog));
			expressionsViewer.refresh();
		}
	}

	private void removeExpression() {
		IStructuredSelection sel = expressionsViewer.getStructuredSelection();
		if (!sel.isEmpty()) {
			expressions.remove(sel.getFirstElement());
			expressionsViewer.refresh();
			validate();
		}
	}

	private void updateButtons() {
		boolean hasSelection = !expressionsViewer.getStructuredSelection().isEmpty();
		editButton.setEnabled(hasSelection);
		removeButton.setEnabled(hasSelection);
	}

	protected void validate() {
		String error = null;
		if (matcherWidget != null && !hasAnyMatcher()) {
			error = "At least one matcher criterion is required (pattern, namespace, root element, publicId, systemId, or grammar)";
		} else if (expressions.isEmpty()) {
			error = getExpressionRequiredError();
		}
		setErrorMessage(error);
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null) {
			ok.setEnabled(error == null);
		}
	}

	/**
	 * Check if at least one matcher criterion is specified.
	 * According to VSCode XML documentation, pattern is optional if other matchers are provided.
	 */
	private boolean hasAnyMatcher() {
		if (!matcherWidget.getPattern().isEmpty()) return true;
		if (matcherWidget.getNamespaceURI() != null && !matcherWidget.getNamespaceURI().isEmpty()) return true;
		if (matcherWidget.getRootElement() != null && !matcherWidget.getRootElement().isEmpty()) return true;
		if (matcherWidget.getPublicId() != null && !matcherWidget.getPublicId().isEmpty()) return true;
		if (matcherWidget.getSystemId() != null && !matcherWidget.getSystemId().isEmpty()) return true;
		if (matcherWidget.getGrammarURI() != null && !matcherWidget.getGrammarURI().isEmpty()) return true;
		return false;
	}

	@Override
	protected void okPressed() {
		result = createEntry();
		saveMatcherToEntry(result);
		setExpressionsToEntry(result, new ArrayList<>(expressions));
		super.okPressed();
	}

	public T getResult() {
		return result;
	}

	// Helper methods for matcher widget
	
	/**
	 * Create the matcher widget. Subclasses can override to provide a custom widget.
	 * 
	 * @param parent the parent composite
	 * @return the matcher widget
	 */
	protected DocumentMatcherWidget createMatcherWidget(Composite parent) {
		return new DocumentMatcherWidget(parent, SWT.NONE);
	}

	protected void loadMatcherFromEntry(T entry) {
		matcherWidget.setPattern(entry.getPattern());
		matcherWidget.setNamespaceURI(entry.getNamespaceURI());
		matcherWidget.setRootElement(entry.getRootElement());
		matcherWidget.setPublicId(entry.getPublicId());
		matcherWidget.setSystemId(entry.getSystemId());
		matcherWidget.setGrammarURI(entry.getGrammarURI());
		// Subclasses can override to load additional matcher fields
	}

	/**
	 * Load default values when creating a new entry. Subclasses can override to
	 * provide default pattern and expressions.
	 */
	protected void loadDefaultValues() {
		// Pattern is optional - user can leave it empty and use other matchers
		// Subclasses can override to set default values
	}

	protected void saveMatcherToEntry(T entry) {
		entry.setPattern(matcherWidget.getPattern());
		entry.setNamespaceURI(matcherWidget.getNamespaceURI());
		entry.setRootElement(matcherWidget.getRootElement());
		entry.setPublicId(matcherWidget.getPublicId());
		entry.setSystemId(matcherWidget.getSystemId());
		entry.setGrammarURI(matcherWidget.getGrammarURI());
		// Subclasses can override to save additional matcher fields
	}

	// Abstract methods to be implemented by subclasses

	/**
	 * @return the title for adding a new entry
	 */
	protected abstract String getAddTitle();

	/**
	 * @return the title for editing an existing entry
	 */
	protected abstract String getEditTitle();

	/**
	 * @return the title for the matcher group
	 */
	protected abstract String getMatcherGroupTitle();

	/**
	 * @return the title for the expressions group
	 */
	protected abstract String getExpressionsGroupTitle();

	/**
	 * @return the error message when pattern is required
	 */
	protected abstract String getPatternRequiredError();

	/**
	 * @return the error message when expression is required
	 */
	protected abstract String getExpressionRequiredError();

	/**
	 * Create the table columns for displaying expressions.
	 * 
	 * @param viewer      the table viewer
	 * @param tableLayout the table layout
	 */
	protected abstract void createExpressionColumns(TableViewer viewer, TableLayout tableLayout);

	/**
	 * Create a dialog for adding or editing an expression.
	 * 
	 * @param expression the expression to edit, or null for adding
	 * @return the dialog (can be any type, e.g., Dialog, InputDialog)
	 */
	protected abstract Object createExpressionDialog(E expression);

	/**
	 * Open the expression dialog and return the result code.
	 * 
	 * @param dialog the dialog to open
	 * @return the result code (Window.OK or Window.CANCEL)
	 */
	protected abstract int openDialog(Object dialog);

	/**
	 * Get the result from the expression dialog.
	 * 
	 * @param dialog the dialog
	 * @return the expression result
	 */
	protected abstract E getDialogResult(Object dialog);

	/**
	 * Get the list of expressions from an entry.
	 * 
	 * @param entry the entry
	 * @return the list of expressions
	 */
	protected abstract List<E> getExpressionsFromEntry(T entry);

	/**
	 * Set the list of expressions to an entry.
	 * 
	 * @param entry       the entry
	 * @param expressions the list of expressions
	 */
	protected abstract void setExpressionsToEntry(T entry, List<E> expressions);

	/**
	 * Create a new entry instance.
	 * 
	 * @return a new entry
	 */
	protected abstract T createEntry();
}
