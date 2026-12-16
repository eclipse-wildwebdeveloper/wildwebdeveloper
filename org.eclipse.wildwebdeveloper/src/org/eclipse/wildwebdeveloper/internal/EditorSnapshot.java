/*******************************************************************************
 * Copyright (c) 2026 Vogella GmbH and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *   Lars Vogel (Vogella GmbH) - initial implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.internal;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.ITextViewer;

/**
 * Editor state at the time of an asynchronous request, to detect responses which no longer apply.
 */
public record EditorSnapshot(ITextViewer viewer, IDocument document, long modificationStamp, int caretOffset) {

	public static EditorSnapshot of(ITextViewer viewer, IDocument document, int caretOffset) {
		return new EditorSnapshot(viewer, document, modificationStampOf(document), caretOffset);
	}

	/** Must be called on the UI thread. */
	public boolean isCurrent() {
		var widget = viewer.getTextWidget();
		if (widget == null || widget.isDisposed() || viewer.getDocument() != document
				|| modificationStampOf(document) != modificationStamp) {
			return false;
		}
		var selection = viewer.getSelectedRange();
		return selection.x == caretOffset && selection.y == 0;
	}

	private static long modificationStampOf(IDocument document) {
		return document instanceof IDocumentExtension4 extension ? extension.getModificationStamp()
				: IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP;
	}
}
