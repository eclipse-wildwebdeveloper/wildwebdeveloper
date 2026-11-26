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
package org.eclipse.wildwebdeveloper.xml.internal.catalog;

import org.eclipse.jface.viewers.LabelProvider;

/**
 * Label provider for {@link BindableCatalogEntry} items.
 * Displays {@code "TYPE  identifier  [GRAMMARTYPE]"}.
 */
public class CatalogEntryLabelProvider extends LabelProvider {

	@Override
	public String getText(Object element) {
		if (element instanceof BindableCatalogEntry entry) {
			String type = entry.entryType != null ? entry.entryType.toUpperCase() : "?"; //$NON-NLS-1$
			String grammar = entry.grammarType != null ? "  [" + entry.grammarType.toUpperCase() + "]" : ""; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
			return type + "  " + entry.identifier + grammar; //$NON-NLS-1$
		}
		return super.getText(element);
	}
}
