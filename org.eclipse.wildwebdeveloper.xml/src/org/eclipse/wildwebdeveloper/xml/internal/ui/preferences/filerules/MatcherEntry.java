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

import java.util.Objects;

/**
 * Represents a single matcher entry with a type and value.
 */
public class MatcherEntry {
	private MatcherType type;
	private String value;

	public MatcherEntry() {
	}

	public MatcherEntry(MatcherType type, String value) {
		this.type = type;
		this.value = value;
	}

	public MatcherType getType() {
		return type;
	}

	public void setType(MatcherType type) {
		this.type = type;
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		this.value = value;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof MatcherEntry)) return false;
		MatcherEntry that = (MatcherEntry) o;
		return type == that.type && Objects.equals(value, that.value);
	}

	@Override
	public int hashCode() {
		return Objects.hash(type, value);
	}

	@Override
	public String toString() {
		return "MatcherEntry{type=" + type + ", value='" + value + "'}";
	}
}
