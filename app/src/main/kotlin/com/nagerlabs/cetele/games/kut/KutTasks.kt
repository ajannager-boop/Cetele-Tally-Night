package com.nagerlabs.cetele.games.kut

import androidx.annotation.StringRes
import com.nagerlabs.cetele.R

enum class KutTask(val key: String, @param:StringRes val titleRes: Int) {
  ONE_TRIPLE_SET("one_triple_set", R.string.kut_task_one_triple_set),
  ONE_TRIPLE_RUN("one_triple_run", R.string.kut_task_one_triple_run),
  ONE_TRIPLE_SET_ONE_TRIPLE_RUN(
    "one_triple_set_one_triple_run",
    R.string.kut_task_one_triple_set_one_triple_run,
  ),
  TWO_TRIPLE_SETS("two_triple_sets", R.string.kut_task_two_triple_sets),
  TWO_TRIPLE_RUNS("two_triple_runs", R.string.kut_task_two_triple_runs),
  TWO_TRIPLE_SETS_ONE_TRIPLE_RUN(
    "two_triple_sets_one_triple_run",
    R.string.kut_task_two_triple_sets_one_triple_run,
  ),
  TWO_TRIPLE_RUNS_ONE_TRIPLE_SET(
    "two_triple_runs_one_triple_set",
    R.string.kut_task_two_triple_runs_one_triple_set,
  ),
  TWO_TRIPLE_RUNS_TWO_TRIPLE_SETS(
    "two_triple_runs_two_triple_sets",
    R.string.kut_task_two_triple_runs_two_triple_sets,
  ),
  THREE_TRIPLE_SETS("three_triple_sets", R.string.kut_task_three_triple_sets),
  THREE_TRIPLE_RUNS("three_triple_runs", R.string.kut_task_three_triple_runs),
  THREE_TRIPLE_SETS_ONE_TRIPLE_RUN(
    "three_triple_sets_one_triple_run",
    R.string.kut_task_three_triple_sets_one_triple_run,
  ),
  THREE_TRIPLE_RUNS_ONE_TRIPLE_SET(
    "three_triple_runs_one_triple_set",
    R.string.kut_task_three_triple_runs_one_triple_set,
  ),
  FOUR_TRIPLE_SETS("four_triple_sets", R.string.kut_task_four_triple_sets),
  FOUR_TRIPLE_RUNS("four_triple_runs", R.string.kut_task_four_triple_runs),
  ONE_FOUR_SET("one_four_set", R.string.kut_task_one_four_set),
  ONE_FOUR_RUN("one_four_run", R.string.kut_task_one_four_run),
  ONE_FOUR_SET_ONE_FOUR_RUN(
    "one_four_set_one_four_run",
    R.string.kut_task_one_four_set_one_four_run,
  ),
  ONE_FOUR_SET_ONE_TRIPLE_RUN(
    "one_four_set_one_triple_run",
    R.string.kut_task_one_four_set_one_triple_run,
  ),
  ONE_FOUR_RUN_ONE_TRIPLE_SET(
    "one_four_run_one_triple_set",
    R.string.kut_task_one_four_run_one_triple_set,
  ),
  TWO_FOUR_SETS("two_four_sets", R.string.kut_task_two_four_sets),
  TWO_FOUR_RUNS("two_four_runs", R.string.kut_task_two_four_runs),
  TWO_FOUR_SETS_ONE_FOUR_RUN(
    "two_four_sets_one_four_run",
    R.string.kut_task_two_four_sets_one_four_run,
  ),
  TWO_FOUR_RUNS_ONE_FOUR_SET(
    "two_four_runs_one_four_set",
    R.string.kut_task_two_four_runs_one_four_set,
  ),
  THREE_FOUR_SETS("three_four_sets", R.string.kut_task_three_four_sets),
  THREE_FOUR_RUNS("three_four_runs", R.string.kut_task_three_four_runs),
  ONE_FIVE_RUN("one_five_run", R.string.kut_task_one_five_run),
  TWO_FIVE_RUNS("two_five_runs", R.string.kut_task_two_five_runs),
  ONE_SIX_RUN("one_six_run", R.string.kut_task_one_six_run),
  TWO_SIX_RUNS("two_six_runs", R.string.kut_task_two_six_runs),
  ONE_SEVEN_RUN("one_seven_run", R.string.kut_task_one_seven_run),
  ONE_EIGHT_RUN("one_eight_run", R.string.kut_task_one_eight_run),
  ONE_FIVE_RUN_ONE_FOUR_SET(
    "one_five_run_one_four_set",
    R.string.kut_task_one_five_run_one_four_set,
  ),
  ONE_SIX_RUN_ONE_FOUR_SET(
    "one_six_run_one_four_set",
    R.string.kut_task_one_six_run_one_four_set,
  ),
  ONE_SEVEN_RUN_ONE_TRIPLE_SET(
    "one_seven_run_one_triple_set",
    R.string.kut_task_one_seven_run_one_triple_set,
  ),
  ONE_EIGHT_RUN_ONE_TRIPLE_SET(
    "one_eight_run_one_triple_set",
    R.string.kut_task_one_eight_run_one_triple_set,
  ),
  THREE_PAIRS("three_pairs", R.string.kut_task_three_pairs),
  FOUR_PAIRS("four_pairs", R.string.kut_task_four_pairs),
  FIVE_PAIRS("five_pairs", R.string.kut_task_five_pairs),
  SIX_PAIRS("six_pairs", R.string.kut_task_six_pairs),
  SEVEN_PAIRS("seven_pairs", R.string.kut_task_seven_pairs),
  THREE_PAIRS_ONE_TRIPLE_SET(
    "three_pairs_one_triple_set",
    R.string.kut_task_three_pairs_one_triple_set,
  ),
  THREE_PAIRS_ONE_TRIPLE_RUN(
    "three_pairs_one_triple_run",
    R.string.kut_task_three_pairs_one_triple_run,
  ),
  THREE_PAIRS_ONE_FOUR_SET(
    "three_pairs_one_four_set",
    R.string.kut_task_three_pairs_one_four_set,
  ),
  THREE_PAIRS_ONE_FOUR_RUN(
    "three_pairs_one_four_run",
    R.string.kut_task_three_pairs_one_four_run,
  ),
  THREE_PAIRS_ONE_FIVE_RUN(
    "three_pairs_one_five_run",
    R.string.kut_task_three_pairs_one_five_run,
  ),
  FOUR_PAIRS_ONE_TRIPLE_SET(
    "four_pairs_one_triple_set",
    R.string.kut_task_four_pairs_one_triple_set,
  ),
  FOUR_PAIRS_ONE_TRIPLE_RUN(
    "four_pairs_one_triple_run",
    R.string.kut_task_four_pairs_one_triple_run,
  ),
  FOUR_PAIRS_ONE_FOUR_SET(
    "four_pairs_one_four_set",
    R.string.kut_task_four_pairs_one_four_set,
  ),
  FOUR_PAIRS_ONE_FOUR_RUN(
    "four_pairs_one_four_run",
    R.string.kut_task_four_pairs_one_four_run,
  ),
  ONE_FIVE_RUN_ONE_TRIPLE_SET(
    "one_five_run_one_triple_set",
    R.string.kut_task_one_five_run_one_triple_set,
  ),
  ONE_SIX_RUN_ONE_TRIPLE_SET(
    "one_six_run_one_triple_set",
    R.string.kut_task_one_six_run_one_triple_set,
  ),
  // Arabitiş oyundan kaldırıldı; bu kayıt yalnızca eski oturumlarda görev adını
  // göstermek için durur, yeni oyunlarda seçilemez.
  ARABITIS("arabitis", R.string.kut_task_arabitis),
  FINAL_ROUND("final_round", R.string.kut_task_final_round),
  ;

  companion object {
    private val byKeyMap: Map<String, KutTask> = entries.associateBy { it.key }

    fun byKey(key: String): KutTask? = byKeyMap[key]

    val regularTasks: List<KutTask> =
      entries.filter { it != ARABITIS && it != FINAL_ROUND }
  }
}
