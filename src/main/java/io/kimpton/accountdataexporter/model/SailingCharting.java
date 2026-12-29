package io.kimpton.accountdataexporter.model;

import java.util.List;
import lombok.Value;

/** Sea charting progress: every charting task, incomplete ones included. */
@Value
public class SailingCharting
{
	int completed;
	int total;
	List<ChartingTask> tasks;
}
