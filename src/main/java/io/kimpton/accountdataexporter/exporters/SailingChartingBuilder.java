package io.kimpton.accountdataexporter.exporters;

import io.kimpton.accountdataexporter.model.ChartingTask;
import io.kimpton.accountdataexporter.model.SailingCharting;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import javax.inject.Inject;
import net.runelite.api.Client;

/** Every sea charting task has its own varbit, listed in {@link SailingChartingTable}. */
public class SailingChartingBuilder
{
	@Inject
	private Client client;

	public SailingCharting build()
	{
		return build(client::getVarbitValue);
	}

	static SailingCharting build(IntUnaryOperator varbits)
	{
		List<ChartingTask> tasks = new ArrayList<>(SailingChartingTable.TASKS.size());
		int completed = 0;
		for (SailingChartingTable.Task task : SailingChartingTable.TASKS)
		{
			boolean done = varbits.applyAsInt(task.varbit) != 0;
			completed += done ? 1 : 0;
			tasks.add(new ChartingTask(task.name, task.type, task.level, task.sea, task.ocean,
				task.miscellaneous, task.hazard, done));
		}
		return new SailingCharting(completed, tasks.size(), tasks);
	}
}
