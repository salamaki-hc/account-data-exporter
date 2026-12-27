package io.kimpton.accountdataexporter.exporters;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import io.kimpton.accountdataexporter.model.BoatFacility;
import io.kimpton.accountdataexporter.model.SailingBoat;
import io.kimpton.accountdataexporter.model.SailingBoats;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.VarbitID;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class SailingBoatsBuilderTest
{
	private static final int SLOOP_ROW = 1000;
	private static final int RAFT_ROW = 1001;
	private static final int DOCK_ROW = 1002;

	/** A slice of the game's tables. Row ids are made up; a cell that was never put reads as null. */
	private static final class FakeGame implements SailingBoatsBuilder.GameData
	{
		private final Map<Integer, Integer> varbits = new HashMap<>();
		private final Map<String, Object[]> fields = new HashMap<>();
		private final Map<String, Integer> index = new HashMap<>();
		private int nextRow = 5000;

		@Override
		public int varbit(int id)
		{
			return varbits.getOrDefault(id, 0);
		}

		@Override
		public List<Integer> rows(int table, int column, Object value)
		{
			Integer row = index.get(table + "/" + column + "/" + value);
			return row == null ? Collections.emptyList() : Collections.singletonList(row);
		}

		@Override
		public Object[] field(int row, int column, int tuple)
		{
			return fields.get(row + "/" + column + "/" + tuple);
		}

		void put(int row, int column, int tuple, Object... values)
		{
			fields.put(row + "/" + column + "/" + tuple, values);
		}

		/** Rows holding the given part names, one per name; a null name leaves the row without one. */
		Object[] named(int nameColumn, String... names)
		{
			Object[] rows = new Object[names.length];
			for (int i = 0; i < names.length; i++)
			{
				rows[i] = nextRow;
				if (names[i] != null)
				{
					put(nextRow, nameColumn, 0, names[i]);
				}
				nextRow++;
			}
			return rows;
		}

		int hotspot(String... options)
		{
			int row = nextRow++;
			put(row, DBTableID.SailingBoatHotspot.COL_OPTION, 0,
				named(DBTableID.SailingBoatFacility.COL_NAME, options));
			return row;
		}
	}

	private final FakeGame game = new FakeGame();

	@Before
	public void tables()
	{
		game.index.put(DBTableID.SailingBoat.ID + "/" + DBTableID.SailingBoat.COL_TYPE_ID + "/2", SLOOP_ROW);
		game.index.put(DBTableID.SailingBoat.ID + "/" + DBTableID.SailingBoat.COL_TYPE_ID + "/0", RAFT_ROW);
		game.index.put(DBTableID.SailingDock.ID + "/" + DBTableID.SailingDock.COL_DOCK_ID + "/7", DOCK_ROW);
		game.put(DOCK_ROW, DBTableID.SailingDock.COL_NICE_NAME, 0, "Port Sarim");

		game.put(SLOOP_ROW, DBTableID.SailingBoat.COL_NAME, 0, "Sloop");
		game.put(SLOOP_ROW, DBTableID.SailingBoat.COL_TEMPORARY_BOAT, 0, 0);
		game.put(SLOOP_ROW, DBTableID.SailingBoat.COL_HULL_OPTION, 0,
			game.named(DBTableID.SailingBoatHull.COL_NAME, "Wooden hull", "Oak hull"));
		game.put(SLOOP_ROW, DBTableID.SailingBoat.COL_KEEL_OPTION, 0,
			game.named(DBTableID.SailingBoatKeel.COL_NAME, "Bronze keel", "Iron keel"));
		game.put(SLOOP_ROW, DBTableID.SailingBoat.COL_STEERING_OPTION, 0,
			game.named(DBTableID.SailingBoatSteering.COL_NAME, "Bronze helm", "Iron helm", "Steel helm", "Mithril helm"));
		game.put(SLOOP_ROW, DBTableID.SailingBoat.COL_SAIL_OPTION, 0,
			game.named(DBTableID.SailingBoatSail.COL_NAME, "Wooden mast and linen sails", "Oak mast and linen sails"));
		game.put(SLOOP_ROW, DBTableID.SailingBoat.COL_BRAZIER_OPTION, 0,
			game.named(DBTableID.SailingBoatBrazier.COL_NAME, "Brazier"));
		game.put(SLOOP_ROW, DBTableID.SailingBoat.COL_FACILITY_AMOUNT, 0, 3);
		// The game lists more hotspots than this boat uses; the amount is what counts.
		game.put(SLOOP_ROW, DBTableID.SailingBoat.COL_HOTSPOT, 3,
			game.hotspot("Bronze hook", "Mithril hook"), game.hotspot("Keg", null), game.hotspot("Oak cargo hold"),
			game.hotspot("Unused"));

		game.put(RAFT_ROW, DBTableID.SailingBoat.COL_NAME, 0, "Raft");
		game.put(RAFT_ROW, DBTableID.SailingBoat.COL_HULL_OPTION, 0,
			game.named(DBTableID.SailingBoatHull.COL_NAME, "Wooden hull"));
		game.put(RAFT_ROW, DBTableID.SailingBoat.COL_FACILITY_AMOUNT, 0, 0);

		int prefix = DBTableID.SailingBoatNameOptions.Row.SAILING_BOAT_NAME_PREFIX_OPTIONS;
		int descriptor = DBTableID.SailingBoatNameOptions.Row.SAILING_BOAT_NAME_DESCRIPTOR_OPTIONS;
		int noun = DBTableID.SailingBoatNameOptions.Row.SAILING_BOAT_NAME_NOUN_OPTIONS;
		game.put(prefix, DBTableID.SailingBoatNameOptions.COL_DEFAULT, 0, "");
		game.put(prefix, DBTableID.SailingBoatNameOptions.COL_OPTION, 0, "The");
		game.put(descriptor, DBTableID.SailingBoatNameOptions.COL_OPTION, 0, "Salty", "Swift");
		game.put(noun, DBTableID.SailingBoatNameOptions.COL_OPTION, 0, "Dog", "Tern");
	}

	/** A sloop in slot 2, docked at Port Sarim, with a mithril helm, oak sails and a mithril hook. */
	private void sloopInSlotTwo()
	{
		game.varbits.put(VarbitID.SAILING_BOAT_2_OWNED, 1);
		game.varbits.put(VarbitID.SAILING_BOAT_2_TYPE, 2);
		game.varbits.put(VarbitID.SAILING_BOAT_2_PORT, 7);
		game.varbits.put(VarbitID.SAILING_BOAT_2_NAME_2, 2);
		game.varbits.put(VarbitID.SAILING_BOAT_2_NAME_3, 2);
		game.varbits.put(VarbitID.SAILING_BOAT_2_STEERING, 3);
		game.varbits.put(VarbitID.SAILING_BOAT_2_SAIL, 1);
		game.varbits.put(VarbitID.SAILING_BOAT_2_HOTSPOT_0, 2);
	}

	private SailingBoat onlyBoat()
	{
		SailingBoats boats = SailingBoatsBuilder.build(game);
		Assert.assertEquals(1, boats.getBoats().size());
		return boats.getBoats().get(0);
	}

	@Test
	public void noOwnedBoatsGiveAnEmptyList()
	{
		Assert.assertEquals(new SailingBoats(0, Collections.emptyList()), SailingBoatsBuilder.build(game));
	}

	@Test
	public void dockedSloopListsEveryPart()
	{
		sloopInSlotTwo();

		Assert.assertEquals(new SailingBoat(2, "Swift Tern", "sloop", false, "docked", "Port Sarim",
			"Wooden hull", "Bronze keel", "Mithril helm", "Oak mast and linen sails", new BoatFacility(null, false, null),
			Arrays.asList(
				new BoatFacility(0, true, "Mithril hook"),
				new BoatFacility(1, false, null),
				new BoatFacility(2, false, null))), onlyBoat());
	}

	@Test
	public void brazierVarbitIsOffsetByOneBecauseZeroMeansNone()
	{
		sloopInSlotTwo();
		game.varbits.put(VarbitID.SAILING_BOAT_2_BRAZIER, 1);

		Assert.assertEquals(new BoatFacility(null, true, "Brazier"), onlyBoat().getBrazier());
	}

	@Test
	public void unreadableFacilityIsStillBuilt()
	{
		sloopInSlotTwo();
		game.varbits.put(VarbitID.SAILING_BOAT_2_HOTSPOT_1, 2); // its row has no name
		game.varbits.put(VarbitID.SAILING_BOAT_2_HOTSPOT_2, 9); // past the end of the option list

		List<BoatFacility> facilities = onlyBoat().getFacilities();
		Assert.assertEquals(new BoatFacility(1, true, null), facilities.get(1));
		Assert.assertEquals(new BoatFacility(2, true, null), facilities.get(2));
	}

	@Test
	public void unreadableTablesLeaveKeysOutInsteadOfReportingEmptySpots()
	{
		sloopInSlotTwo();
		game.varbits.put(VarbitID.SAILING_BOAT_2_TYPE, 30); // no such row

		SailingBoat boat = onlyBoat();
		JsonObject json = new Gson().toJsonTree(boat).getAsJsonObject();
		for (String key : new String[]{"type", "temporary", "hull", "keel", "helm", "sails", "brazier", "facilities"})
		{
			Assert.assertFalse(key, json.has(key));
		}
		Assert.assertEquals("Swift Tern", boat.getName());
		Assert.assertEquals("Port Sarim", boat.getPort());
	}

	@Test
	public void unknownFacilityAmountLeavesFacilitiesOut()
	{
		sloopInSlotTwo();
		game.fields.remove(SLOOP_ROW + "/" + DBTableID.SailingBoat.COL_FACILITY_AMOUNT + "/0");

		Assert.assertNull(onlyBoat().getFacilities());
	}

	@Test
	public void unreadableNameWordLeavesTheNameOut()
	{
		sloopInSlotTwo();
		game.varbits.put(VarbitID.SAILING_BOAT_2_NAME_3, 40);

		Assert.assertNull(onlyBoat().getName());
	}

	@Test
	public void raftHasNoKeelOrBrazier()
	{
		game.varbits.put(VarbitID.SAILING_BOAT_1_OWNED, 1);

		SailingBoat raft = onlyBoat();
		Assert.assertEquals("raft", raft.getType());
		Assert.assertEquals("Wooden hull", raft.getHull());
		Assert.assertNull(raft.getKeel());
		Assert.assertNull(raft.getBrazier());
		Assert.assertEquals(Collections.emptyList(), raft.getFacilities());
	}

	@Test
	public void boatWithoutTheOwnedFlagCountsWhenItHasAPortOrName()
	{
		game.varbits.put(VarbitID.SAILING_BOAT_3_PORT, 7);
		game.varbits.put(VarbitID.SAILING_BOAT_5_NAME_2, 1);

		SailingBoats boats = SailingBoatsBuilder.build(game);
		Assert.assertEquals(2, boats.getOwned());
		Assert.assertEquals(Arrays.asList(3, 5),
			boats.getBoats().stream().map(SailingBoat::getSlot).collect(Collectors.toList()));
	}

	@Test
	public void portVarbitDecidesTheState()
	{
		sloopInSlotTwo();
		Map<Integer, String> states = new HashMap<>();
		states.put(0, "at_sea");
		states.put(253, "lost");
		states.put(254, "capsized");
		states.put(255, "bottled");
		states.put(99, "docked"); // a dock the table doesn't know
		states.forEach((port, state) ->
		{
			game.varbits.put(VarbitID.SAILING_BOAT_2_PORT, port);
			Assert.assertEquals(state, onlyBoat().getState());
			Assert.assertNull(onlyBoat().getPort());
		});
	}

	@Test
	public void lastBoardedBoatIsAboardOrAtTheShipyard()
	{
		sloopInSlotTwo();
		game.varbits.put(VarbitID.SAILING_LAST_PERSONAL_BOAT_BOARDED, 2);
		Assert.assertEquals("docked", onlyBoat().getState());

		game.varbits.put(VarbitID.SAILING_SIDEPANEL_SHIPYARD_MODE, 1);
		Assert.assertEquals("shipyard", onlyBoat().getState());

		game.varbits.put(VarbitID.SAILING_BOARDED_BOAT, 1);
		Assert.assertEquals("aboard", onlyBoat().getState());

		game.varbits.put(VarbitID.SAILING_LAST_PERSONAL_BOAT_BOARDED, 1);
		Assert.assertEquals("docked", onlyBoat().getState());
	}

	@Test
	public void everyVarbitBelongsToOneSlot()
	{
		int count = SailingBoatsBuilder.SLOTS.stream().mapToInt(s -> s.all().size()).sum();
		long distinct = SailingBoatsBuilder.SLOTS.stream().flatMap(s -> s.all().stream()).distinct().count();
		Assert.assertEquals(5, SailingBoatsBuilder.SLOTS.size());
		Assert.assertEquals(5 * (11 + 13), count);
		Assert.assertEquals(count, distinct);
	}

	@Test
	public void jsonRoundTrips()
	{
		sloopInSlotTwo();
		Gson gson = new Gson();
		SailingBoats original = SailingBoatsBuilder.build(game);
		Assert.assertEquals(original, gson.fromJson(gson.toJson(original), SailingBoats.class));
	}
}
