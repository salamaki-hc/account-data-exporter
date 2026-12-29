package io.kimpton.accountdataexporter.model;

import lombok.Value;

/** One sea charting task. {@code miscellaneous} tasks lie in {@code sea} but the captain's log
 *  counts them separately, not towards that sea or ocean. {@code hazard} is null when the task can
 *  be reached without sailing through one. */
@Value
public class ChartingTask
{
	String name;
	String type;
	int level;
	String sea;
	String ocean;
	boolean miscellaneous;
	String hazard;
	boolean completed;
}
