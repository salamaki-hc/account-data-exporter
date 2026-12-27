package io.kimpton.accountdataexporter.model;

import lombok.Value;

/** One buildable spot on a boat. {@code hotspot} is the game's 0-based index, null for the brazier.
 *  {@code name} is null when nothing is built, or when something is but its name can't be read. */
@Value
public class BoatFacility
{
	Integer hotspot;
	boolean built;
	String name;
}
