package io.kimpton.accountdataexporter.model;

import java.util.List;
import lombok.Value;

/** Every owned boat with the parts installed on it, in slot order. */
@Value
public class SailingBoats
{
	int owned;
	List<SailingBoat> boats;
}
