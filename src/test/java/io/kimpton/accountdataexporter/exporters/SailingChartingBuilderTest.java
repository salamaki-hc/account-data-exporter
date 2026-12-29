package io.kimpton.accountdataexporter.exporters;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import io.kimpton.accountdataexporter.model.ChartingTask;
import io.kimpton.accountdataexporter.model.SailingCharting;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.gameval.VarbitID;
import org.junit.Assert;
import org.junit.Test;

public class SailingChartingBuilderTest
{
	private static SailingCharting buildWith(Integer... setVarbits)
	{
		Set<Integer> set = new HashSet<>(Arrays.asList(setVarbits));
		return SailingChartingBuilder.build(id -> set.contains(id) ? 1 : 0);
	}

	@Test
	public void tableHasEveryTaskOnce()
	{
		Assert.assertEquals(358, SailingChartingTable.TASKS.size());

		Set<Integer> varbits = new HashSet<>();
		Map<String, Integer> perType = new HashMap<>();
		for (SailingChartingTable.Task task : SailingChartingTable.TASKS)
		{
			Assert.assertTrue("duplicate varbit for " + task.name, varbits.add(task.varbit));
			perType.merge(task.type, 1, Integer::sum);
		}

		Map<String, Integer> expected = new HashMap<>();
		expected.put("generic", 94);
		expected.put("crate", 65);
		expected.put("spyglass", 57);
		expected.put("diving", 57);
		expected.put("current", 54);
		expected.put("weather", 31);
		Assert.assertEquals(expected, perType);
		// Row named after Porth Gwenith, varbit named after Vagabonds Rest.
		Assert.assertTrue(varbits.contains(VarbitID.SAILING_CHARTING_WEATHER_TROLL_VAGABONDS_REST_COMPLETE));
		Assert.assertFalse(varbits.contains(VarbitID.SAILING_CHARTING_FULL_COMPLETION_EVER_COMPLETE));
	}

	@Test
	public void typesMatchTheVarbitNames() throws IllegalAccessException
	{
		Map<String, String> prefixes = new HashMap<>();
		prefixes.put("generic", "SAILING_CHARTING_GENERIC_");
		prefixes.put("crate", "SAILING_CHARTING_DRINK_CRATE_");
		prefixes.put("spyglass", "SAILING_CHARTING_SPYGLASS_");
		prefixes.put("diving", "SAILING_CHARTING_MERMAID_GUIDE_");
		prefixes.put("current", "SAILING_CHARTING_CURRENT_DUCK_");
		prefixes.put("weather", "SAILING_CHARTING_WEATHER_TROLL_");

		Map<Integer, String> names = new HashMap<>();
		for (Field field : VarbitID.class.getFields())
		{
			if (field.getName().startsWith("SAILING_CHARTING_") && field.getName().endsWith("_COMPLETE"))
			{
				names.put(field.getInt(null), field.getName());
			}
		}
		for (SailingChartingTable.Task task : SailingChartingTable.TASKS)
		{
			String varbit = names.get(task.varbit);
			Assert.assertTrue(task.name + " uses " + varbit, varbit != null && varbit.startsWith(prefixes.get(task.type)));
		}
	}

	@Test
	public void everySeaIsInOneOcean()
	{
		Map<String, String> oceans = new HashMap<>();
		int miscellaneous = 0;
		for (SailingChartingTable.Task task : SailingChartingTable.TASKS)
		{
			String other = oceans.putIfAbsent(task.sea, task.ocean);
			Assert.assertTrue(task.sea + " is in two oceans", other == null || other.equals(task.ocean));
			miscellaneous += task.miscellaneous ? 1 : 0;
		}
		Assert.assertEquals(70, oceans.size());
		Assert.assertEquals(6, new HashSet<>(oceans.values()).size());
		Assert.assertEquals(33, miscellaneous);
	}

	@Test
	public void miscellaneousTasksDoNotCountTowardsTheirSea()
	{
		Map<String, Integer> perSea = new HashMap<>();
		for (SailingChartingTable.Task task : SailingChartingTable.TASKS)
		{
			perSea.merge(task.sea, task.miscellaneous ? 0 : 1, Integer::sum);
		}
		// Bay of Sarim also has a miscellaneous current task.
		Assert.assertEquals(Integer.valueOf(5), perSea.get("Bay of Sarim"));
		Assert.assertEquals(Integer.valueOf(5), perSea.get("Soul Bay"));
	}

	@Test
	public void onlySetVarbitsCountAsCompleted()
	{
		SailingCharting charting = buildWith(VarbitID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES_COMPLETE,
			VarbitID.SAILING_CHARTING_FULL_COMPLETION_EVER_COMPLETE);

		Assert.assertEquals(1, charting.getCompleted());
		Assert.assertEquals(358, charting.getTotal());
		Assert.assertEquals(358, charting.getTasks().size());
		List<ChartingTask> done = charting.getTasks().stream()
			.filter(ChartingTask::isCompleted).collect(Collectors.toList());
		Assert.assertEquals(
			Arrays.asList(new ChartingTask("Find a sealed crate near the Pandemonium and sample the contents.",
				"crate", 12, "Kharidian Sea", "Ardent Ocean", true, null, true)),
			done);
		Assert.assertTrue(charting.getTasks().contains(
			new ChartingTask("Find some interesting sea life in the middle of Soul Bay.",
				"generic", 1, "Soul Bay", "Shrouded Ocean", false, null, false)));
	}

	@Test
	public void hazardIsOnlyPresentWhereThereIsOneAndRoundTrips()
	{
		Gson gson = new Gson();
		SailingCharting original = buildWith(VarbitID.SAILING_CHARTING_SPYGLASS_CAPE_SOUL_ISLAND_COMPLETE);

		Assert.assertEquals("Fetid waters", original.getTasks().stream()
			.filter(ChartingTask::isCompleted).findFirst().get().getHazard());
		JsonObject json = gson.toJsonTree(original).getAsJsonObject();
		Assert.assertFalse(json.getAsJsonArray("tasks").get(0).getAsJsonObject().has("hazard"));
		Assert.assertEquals(original, gson.fromJson(json, SailingCharting.class));
	}
}
