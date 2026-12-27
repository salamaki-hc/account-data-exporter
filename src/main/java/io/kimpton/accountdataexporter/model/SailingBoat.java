package io.kimpton.accountdataexporter.model;

import java.util.List;
import lombok.Value;

/** One owned boat. Anything that can't be read is null, never reported as empty or not built. */
@Value
public class SailingBoat
{
	int slot;
	String name;
	String type;
	Boolean temporary;
	String state;
	String port;
	String hull;
	String keel;
	String helm;
	String sails;
	BoatFacility brazier;
	List<BoatFacility> facilities;
}
