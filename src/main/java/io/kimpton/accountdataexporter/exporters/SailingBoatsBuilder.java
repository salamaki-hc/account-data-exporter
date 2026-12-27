package io.kimpton.accountdataexporter.exporters;

import io.kimpton.accountdataexporter.model.BoatFacility;
import io.kimpton.accountdataexporter.model.SailingBoat;
import io.kimpton.accountdataexporter.model.SailingBoats;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.VarbitID;

/** The parts on each owned boat. A boat's varbits hold positions in option lists, and the lists
 *  (which differ per boat type) and part names come from the game's DB tables. */
public class SailingBoatsBuilder
{
	// Values of the port varbit that aren't docks.
	private static final int PORT_AT_SEA = 0;
	private static final int PORT_LOST = 253;
	private static final int PORT_CAPSIZED = 254;
	private static final int PORT_BOTTLED = 255;

	/** The varbits and DB tables, so tests can stand in for the client. */
	interface GameData
	{
		int varbit(int id);

		/** Null or empty when nothing matches or the table can't be read. */
		List<Integer> rows(int table, int column, Object value);

		/** Null or empty when there is no such row or value. */
		Object[] field(int row, int column, int tuple);
	}

	static final class Slot
	{
		final int owned;
		final int type;
		final int port;
		final List<Integer> name;
		final int hull;
		final int keel;
		final int helm;
		final int sails;
		final int brazier;
		final List<Integer> hotspots;

		Slot(int owned, int type, int port, List<Integer> name, int hull, int keel, int helm, int sails, int brazier,
			Integer... hotspots)
		{
			this.owned = owned;
			this.type = type;
			this.port = port;
			this.name = name;
			this.hull = hull;
			this.keel = keel;
			this.helm = helm;
			this.sails = sails;
			this.brazier = brazier;
			this.hotspots = Arrays.asList(hotspots);
		}

		List<Integer> all()
		{
			List<Integer> all = new ArrayList<>(Arrays.asList(owned, type, port, hull, keel, helm, sails, brazier));
			all.addAll(name);
			all.addAll(hotspots);
			return all;
		}
	}

	static final List<Slot> SLOTS = Collections.unmodifiableList(Arrays.asList(
		new Slot(VarbitID.SAILING_BOAT_1_OWNED, VarbitID.SAILING_BOAT_1_TYPE, VarbitID.SAILING_BOAT_1_PORT,
			Arrays.asList(VarbitID.SAILING_BOAT_1_NAME_1, VarbitID.SAILING_BOAT_1_NAME_2, VarbitID.SAILING_BOAT_1_NAME_3),
			VarbitID.SAILING_BOAT_1_HULL, VarbitID.SAILING_BOAT_1_KEEL, VarbitID.SAILING_BOAT_1_STEERING,
			VarbitID.SAILING_BOAT_1_SAIL, VarbitID.SAILING_BOAT_1_BRAZIER,
			VarbitID.SAILING_BOAT_1_HOTSPOT_0, VarbitID.SAILING_BOAT_1_HOTSPOT_1, VarbitID.SAILING_BOAT_1_HOTSPOT_2,
			VarbitID.SAILING_BOAT_1_HOTSPOT_3, VarbitID.SAILING_BOAT_1_HOTSPOT_4, VarbitID.SAILING_BOAT_1_HOTSPOT_5,
			VarbitID.SAILING_BOAT_1_HOTSPOT_6, VarbitID.SAILING_BOAT_1_HOTSPOT_7, VarbitID.SAILING_BOAT_1_HOTSPOT_8,
			VarbitID.SAILING_BOAT_1_HOTSPOT_9, VarbitID.SAILING_BOAT_1_HOTSPOT_10, VarbitID.SAILING_BOAT_1_HOTSPOT_11,
			VarbitID.SAILING_BOAT_1_HOTSPOT_12),
		new Slot(VarbitID.SAILING_BOAT_2_OWNED, VarbitID.SAILING_BOAT_2_TYPE, VarbitID.SAILING_BOAT_2_PORT,
			Arrays.asList(VarbitID.SAILING_BOAT_2_NAME_1, VarbitID.SAILING_BOAT_2_NAME_2, VarbitID.SAILING_BOAT_2_NAME_3),
			VarbitID.SAILING_BOAT_2_HULL, VarbitID.SAILING_BOAT_2_KEEL, VarbitID.SAILING_BOAT_2_STEERING,
			VarbitID.SAILING_BOAT_2_SAIL, VarbitID.SAILING_BOAT_2_BRAZIER,
			VarbitID.SAILING_BOAT_2_HOTSPOT_0, VarbitID.SAILING_BOAT_2_HOTSPOT_1, VarbitID.SAILING_BOAT_2_HOTSPOT_2,
			VarbitID.SAILING_BOAT_2_HOTSPOT_3, VarbitID.SAILING_BOAT_2_HOTSPOT_4, VarbitID.SAILING_BOAT_2_HOTSPOT_5,
			VarbitID.SAILING_BOAT_2_HOTSPOT_6, VarbitID.SAILING_BOAT_2_HOTSPOT_7, VarbitID.SAILING_BOAT_2_HOTSPOT_8,
			VarbitID.SAILING_BOAT_2_HOTSPOT_9, VarbitID.SAILING_BOAT_2_HOTSPOT_10, VarbitID.SAILING_BOAT_2_HOTSPOT_11,
			VarbitID.SAILING_BOAT_2_HOTSPOT_12),
		new Slot(VarbitID.SAILING_BOAT_3_OWNED, VarbitID.SAILING_BOAT_3_TYPE, VarbitID.SAILING_BOAT_3_PORT,
			Arrays.asList(VarbitID.SAILING_BOAT_3_NAME_1, VarbitID.SAILING_BOAT_3_NAME_2, VarbitID.SAILING_BOAT_3_NAME_3),
			VarbitID.SAILING_BOAT_3_HULL, VarbitID.SAILING_BOAT_3_KEEL, VarbitID.SAILING_BOAT_3_STEERING,
			VarbitID.SAILING_BOAT_3_SAIL, VarbitID.SAILING_BOAT_3_BRAZIER,
			VarbitID.SAILING_BOAT_3_HOTSPOT_0, VarbitID.SAILING_BOAT_3_HOTSPOT_1, VarbitID.SAILING_BOAT_3_HOTSPOT_2,
			VarbitID.SAILING_BOAT_3_HOTSPOT_3, VarbitID.SAILING_BOAT_3_HOTSPOT_4, VarbitID.SAILING_BOAT_3_HOTSPOT_5,
			VarbitID.SAILING_BOAT_3_HOTSPOT_6, VarbitID.SAILING_BOAT_3_HOTSPOT_7, VarbitID.SAILING_BOAT_3_HOTSPOT_8,
			VarbitID.SAILING_BOAT_3_HOTSPOT_9, VarbitID.SAILING_BOAT_3_HOTSPOT_10, VarbitID.SAILING_BOAT_3_HOTSPOT_11,
			VarbitID.SAILING_BOAT_3_HOTSPOT_12),
		new Slot(VarbitID.SAILING_BOAT_4_OWNED, VarbitID.SAILING_BOAT_4_TYPE, VarbitID.SAILING_BOAT_4_PORT,
			Arrays.asList(VarbitID.SAILING_BOAT_4_NAME_1, VarbitID.SAILING_BOAT_4_NAME_2, VarbitID.SAILING_BOAT_4_NAME_3),
			VarbitID.SAILING_BOAT_4_HULL, VarbitID.SAILING_BOAT_4_KEEL, VarbitID.SAILING_BOAT_4_STEERING,
			VarbitID.SAILING_BOAT_4_SAIL, VarbitID.SAILING_BOAT_4_BRAZIER,
			VarbitID.SAILING_BOAT_4_HOTSPOT_0, VarbitID.SAILING_BOAT_4_HOTSPOT_1, VarbitID.SAILING_BOAT_4_HOTSPOT_2,
			VarbitID.SAILING_BOAT_4_HOTSPOT_3, VarbitID.SAILING_BOAT_4_HOTSPOT_4, VarbitID.SAILING_BOAT_4_HOTSPOT_5,
			VarbitID.SAILING_BOAT_4_HOTSPOT_6, VarbitID.SAILING_BOAT_4_HOTSPOT_7, VarbitID.SAILING_BOAT_4_HOTSPOT_8,
			VarbitID.SAILING_BOAT_4_HOTSPOT_9, VarbitID.SAILING_BOAT_4_HOTSPOT_10, VarbitID.SAILING_BOAT_4_HOTSPOT_11,
			VarbitID.SAILING_BOAT_4_HOTSPOT_12),
		new Slot(VarbitID.SAILING_BOAT_5_OWNED, VarbitID.SAILING_BOAT_5_TYPE, VarbitID.SAILING_BOAT_5_PORT,
			Arrays.asList(VarbitID.SAILING_BOAT_5_NAME_1, VarbitID.SAILING_BOAT_5_NAME_2, VarbitID.SAILING_BOAT_5_NAME_3),
			VarbitID.SAILING_BOAT_5_HULL, VarbitID.SAILING_BOAT_5_KEEL, VarbitID.SAILING_BOAT_5_STEERING,
			VarbitID.SAILING_BOAT_5_SAIL, VarbitID.SAILING_BOAT_5_BRAZIER,
			VarbitID.SAILING_BOAT_5_HOTSPOT_0, VarbitID.SAILING_BOAT_5_HOTSPOT_1, VarbitID.SAILING_BOAT_5_HOTSPOT_2,
			VarbitID.SAILING_BOAT_5_HOTSPOT_3, VarbitID.SAILING_BOAT_5_HOTSPOT_4, VarbitID.SAILING_BOAT_5_HOTSPOT_5,
			VarbitID.SAILING_BOAT_5_HOTSPOT_6, VarbitID.SAILING_BOAT_5_HOTSPOT_7, VarbitID.SAILING_BOAT_5_HOTSPOT_8,
			VarbitID.SAILING_BOAT_5_HOTSPOT_9, VarbitID.SAILING_BOAT_5_HOTSPOT_10, VarbitID.SAILING_BOAT_5_HOTSPOT_11,
			VarbitID.SAILING_BOAT_5_HOTSPOT_12)));

	private static final List<Integer> NAME_ROWS = Collections.unmodifiableList(Arrays.asList(
		DBTableID.SailingBoatNameOptions.Row.SAILING_BOAT_NAME_PREFIX_OPTIONS,
		DBTableID.SailingBoatNameOptions.Row.SAILING_BOAT_NAME_DESCRIPTOR_OPTIONS,
		DBTableID.SailingBoatNameOptions.Row.SAILING_BOAT_NAME_NOUN_OPTIONS));

	@Inject
	private Client client;

	public SailingBoats build()
	{
		return build(new GameData()
		{
			@Override
			public int varbit(int id)
			{
				return client.getVarbitValue(id);
			}

			@Override
			public List<Integer> rows(int table, int column, Object value)
			{
				try
				{
					return client.getDBRowsByValue(table, column, 0, value);
				}
				catch (RuntimeException e)
				{
					return null;
				}
			}

			@Override
			public Object[] field(int row, int column, int tuple)
			{
				try
				{
					return client.getDBTableField(row, column, tuple);
				}
				catch (RuntimeException e)
				{
					// The client can throw for a tuple the row doesn't have.
					return null;
				}
			}
		});
	}

	static SailingBoats build(GameData game)
	{
		List<SailingBoat> boats = new ArrayList<>();
		for (int i = 0; i < SLOTS.size(); i++)
		{
			Slot slot = SLOTS.get(i);
			// The owned flag isn't set for every boat, but a port or the middle name word is.
			if (game.varbit(slot.owned) != 0 || game.varbit(slot.port) != 0 || game.varbit(slot.name.get(1)) != 0)
			{
				boats.add(boat(game, i + 1, slot));
			}
		}
		return new SailingBoats(boats.size(), boats);
	}

	private static SailingBoat boat(GameData game, int number, Slot slot)
	{
		Integer row = firstRow(game.rows(DBTableID.SailingBoat.ID, DBTableID.SailingBoat.COL_TYPE_ID,
			game.varbit(slot.type)));
		String type = string(field(game, row, DBTableID.SailingBoat.COL_NAME, 0), 0);
		Integer temporary = integer(field(game, row, DBTableID.SailingBoat.COL_TEMPORARY_BOAT, 0), 0);
		int port = game.varbit(slot.port);
		String state = state(game, number, port);

		return new SailingBoat(number,
			name(game, slot),
			type == null ? null : type.toLowerCase(Locale.ROOT),
			temporary == null ? null : temporary != 0,
			state,
			"docked".equals(state) ? portName(game, port) : null,
			part(game, row, DBTableID.SailingBoat.COL_HULL_OPTION, slot.hull, DBTableID.SailingBoatHull.COL_NAME),
			part(game, row, DBTableID.SailingBoat.COL_KEEL_OPTION, slot.keel, DBTableID.SailingBoatKeel.COL_NAME),
			part(game, row, DBTableID.SailingBoat.COL_STEERING_OPTION, slot.helm, DBTableID.SailingBoatSteering.COL_NAME),
			part(game, row, DBTableID.SailingBoat.COL_SAIL_OPTION, slot.sails, DBTableID.SailingBoatSail.COL_NAME),
			brazier(game, row, slot),
			facilities(game, row, slot));
	}

	private static String state(GameData game, int number, int port)
	{
		if (game.varbit(VarbitID.SAILING_LAST_PERSONAL_BOAT_BOARDED) == number)
		{
			if (game.varbit(VarbitID.SAILING_BOARDED_BOAT) == 1)
			{
				return "aboard";
			}
			if (game.varbit(VarbitID.SAILING_SIDEPANEL_SHIPYARD_MODE) == 1)
			{
				return "shipyard";
			}
		}
		switch (port)
		{
			case PORT_AT_SEA: return "at_sea";
			case PORT_LOST: return "lost";
			case PORT_CAPSIZED: return "capsized";
			case PORT_BOTTLED: return "bottled";
			default: return "docked";
		}
	}

	private static String portName(GameData game, int port)
	{
		Integer dock = firstRow(game.rows(DBTableID.SailingDock.ID, DBTableID.SailingDock.COL_DOCK_ID, port));
		return string(field(game, dock, DBTableID.SailingDock.COL_NICE_NAME, 0), 0);
	}

	/** Three words, each 0 for its default (which can be blank) or a 1-based position in its list. */
	private static String name(GameData game, Slot slot)
	{
		List<String> words = new ArrayList<>();
		for (int i = 0; i < NAME_ROWS.size(); i++)
		{
			int value = game.varbit(slot.name.get(i));
			String word = value == 0
				? string(field(game, NAME_ROWS.get(i), DBTableID.SailingBoatNameOptions.COL_DEFAULT, 0), 0)
				: string(field(game, NAME_ROWS.get(i), DBTableID.SailingBoatNameOptions.COL_OPTION, 0), value - 1);
			if (word != null)
			{
				words.add(word);
			}
			else if (value != 0)
			{
				return null;
			}
		}
		return words.isEmpty() ? null : String.join(" ", words);
	}

	/** Hull, keel, helm and sails are always fitted, so their varbit is the position itself. */
	private static String part(GameData game, Integer boatRow, int optionColumn, int varbit, int nameColumn)
	{
		return optionName(game, boatRow, optionColumn, game.varbit(varbit), nameColumn);
	}

	private static BoatFacility brazier(GameData game, Integer boatRow, Slot slot)
	{
		Object[] options = field(game, boatRow, DBTableID.SailingBoat.COL_BRAZIER_OPTION, 0);
		if (options.length == 0)
		{
			return null;
		}
		return facility(game, null, boatRow, DBTableID.SailingBoat.COL_BRAZIER_OPTION, game.varbit(slot.brazier),
			DBTableID.SailingBoatBrazier.COL_NAME);
	}

	private static List<BoatFacility> facilities(GameData game, Integer boatRow, Slot slot)
	{
		Integer amount = integer(field(game, boatRow, DBTableID.SailingBoat.COL_FACILITY_AMOUNT, 0), 0);
		if (amount == null)
		{
			return null;
		}
		Object[] hotspotRows = field(game, boatRow, DBTableID.SailingBoat.COL_HOTSPOT, 3);
		List<BoatFacility> facilities = new ArrayList<>();
		for (int i = 0; i < Math.min(amount, slot.hotspots.size()); i++)
		{
			facilities.add(facility(game, i, integer(hotspotRows, i), DBTableID.SailingBoatHotspot.COL_OPTION,
				game.varbit(slot.hotspots.get(i)), DBTableID.SailingBoatFacility.COL_NAME));
		}
		return facilities;
	}

	/** Spots that can be empty store 0 for empty and a 1-based position otherwise. */
	private static BoatFacility facility(GameData game, Integer hotspot, Integer optionRow, int optionColumn, int value,
		int nameColumn)
	{
		return new BoatFacility(hotspot, value != 0,
			value == 0 ? null : optionName(game, optionRow, optionColumn, value - 1, nameColumn));
	}

	private static String optionName(GameData game, Integer row, int optionColumn, int position, int nameColumn)
	{
		return string(field(game, integer(field(game, row, optionColumn, 0), position), nameColumn, 0), 0);
	}

	private static Integer firstRow(List<Integer> rows)
	{
		return rows == null || rows.isEmpty() ? null : rows.get(0);
	}

	private static Object[] field(GameData game, Integer row, int column, int tuple)
	{
		Object[] values = row == null || row < 0 ? null : game.field(row, column, tuple);
		return values == null ? new Object[0] : values;
	}

	private static Integer integer(Object[] values, int index)
	{
		Object value = index < values.length ? values[index] : null;
		if (value instanceof Boolean)
		{
			return (Boolean) value ? 1 : 0;
		}
		return value instanceof Number ? (Integer) ((Number) value).intValue() : null;
	}

	/** Null when missing or blank. */
	private static String string(Object[] values, int index)
	{
		Object value = index < values.length ? values[index] : null;
		String text = value == null ? "" : value.toString().trim();
		return text.isEmpty() ? null : text;
	}
}
