package com.habittracker.dao;

import com.habittracker.model.Goal;
import com.habittracker.model.DailyCompletion;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class GoalDAO {

    private static final Logger LOGGER = Logger.getLogger(GoalDAO.class.getName());

    private Connection getConn() {
        return DatabaseManager.getInstance().getConnection();
    }

    // ── GOALS ─────────────────────────────────────────────────────────────────

    public List<Goal> getAllActiveGoals() {
        List<Goal> goals = new ArrayList<>();
        try {
            PreparedStatement ps = getConn().prepareStatement(
                "SELECT * FROM goals WHERE active = 1 ORDER BY sort_order"
            );
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                goals.add(new Goal(rs.getInt("id"), rs.getString("name"), rs.getInt("sort_order")));
            }
            rs.close(); ps.close();
        } catch (SQLException e) {
            LOGGER.severe("getAllActiveGoals: " + e.getMessage());
        }
        return goals;
    }

    public void addGoal(String name) {
        try {
            PreparedStatement ps = getConn().prepareStatement(
                "INSERT INTO goals (name, sort_order) VALUES (?, (SELECT COALESCE(MAX(sort_order),0)+1 FROM goals))"
            );
            ps.setString(1, name);
            ps.executeUpdate();
            ps.close();
        } catch (SQLException e) {
            LOGGER.severe("addGoal: " + e.getMessage());
        }
    }

    public void deleteGoal(int goalId) {
        try {
            PreparedStatement ps = getConn().prepareStatement("UPDATE goals SET active = 0 WHERE id = ?");
            ps.setInt(1, goalId);
            ps.executeUpdate();
            ps.close();
        } catch (SQLException e) {
            LOGGER.severe("deleteGoal: " + e.getMessage());
        }
    }

    public void renameGoal(int goalId, String newName) {
        try {
            PreparedStatement ps = getConn().prepareStatement("UPDATE goals SET name = ? WHERE id = ?");
            ps.setString(1, newName);
            ps.setInt(2, goalId);
            ps.executeUpdate();
            ps.close();
        } catch (SQLException e) {
            LOGGER.severe("renameGoal: " + e.getMessage());
        }
    }

    // ── DAILY COMPLETIONS ─────────────────────────────────────────────────────

    /**
     * Returns map of goalId -> list of completed days (1-31) for a given month/year.
     */
    public Map<Integer, List<Integer>> getCompletionsForMonth(int year, int month) {
        Map<Integer, List<Integer>> result = new HashMap<>();
        try {
            PreparedStatement ps = getConn().prepareStatement(
                "SELECT goal_id, day FROM daily_completions WHERE year=? AND month=? AND completed=1"
            );
            ps.setInt(1, year);
            ps.setInt(2, month);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int goalId = rs.getInt("goal_id");
                int day = rs.getInt("day");
                result.computeIfAbsent(goalId, k -> new ArrayList<>()).add(day);
            }
            rs.close(); ps.close();
        } catch (SQLException e) {
            LOGGER.severe("getCompletionsForMonth: " + e.getMessage());
        }
        return result;
    }

    /**
     * Toggle completion for a specific goal/day. Returns new state (true = completed).
     */
    public boolean toggleCompletion(int goalId, int year, int month, int day) {
        try {
            // Check current state
            PreparedStatement check = getConn().prepareStatement(
                "SELECT completed FROM daily_completions WHERE goal_id=? AND year=? AND month=? AND day=?"
            );
            check.setInt(1, goalId); check.setInt(2, year);
            check.setInt(3, month); check.setInt(4, day);
            ResultSet rs = check.executeQuery();

            if (rs.next()) {
                int current = rs.getInt("completed");
                rs.close(); check.close();
                int newVal = current == 1 ? 0 : 1;
                PreparedStatement update = getConn().prepareStatement(
                    "UPDATE daily_completions SET completed=? WHERE goal_id=? AND year=? AND month=? AND day=?"
                );
                update.setInt(1, newVal); update.setInt(2, goalId);
                update.setInt(3, year); update.setInt(4, month); update.setInt(5, day);
                update.executeUpdate(); update.close();
                return newVal == 1;
            } else {
                rs.close(); check.close();
                PreparedStatement insert = getConn().prepareStatement(
                    "INSERT INTO daily_completions (goal_id, year, month, day, completed) VALUES (?,?,?,?,1)"
                );
                insert.setInt(1, goalId); insert.setInt(2, year);
                insert.setInt(3, month); insert.setInt(4, day);
                insert.executeUpdate(); insert.close();
                return true;
            }
        } catch (SQLException e) {
            LOGGER.severe("toggleCompletion: " + e.getMessage());
            return false;
        }
    }

    /**
     * Stats per goal: current streak, best streak, completed count
     */
    public Map<Integer, int[]> getGoalStatsForMonth(int year, int month) {
        Map<Integer, int[]> stats = new HashMap<>();
        Map<Integer, List<Integer>> completions = getCompletionsForMonth(year, month);
        List<Goal> goals = getAllActiveGoals();

        // Get days in month
        java.time.YearMonth ym = java.time.YearMonth.of(year, month);
        int daysInMonth = ym.lengthOfMonth();

        for (Goal goal : goals) {
            List<Integer> days = completions.getOrDefault(goal.getId(), new ArrayList<>());
            int completed = days.size();

            // Current streak (from end of month backwards)
            int currentStreak = 0;
            for (int d = daysInMonth; d >= 1; d--) {
                if (days.contains(d)) currentStreak++;
                else break;
            }

            // Best streak
            int bestStreak = 0, tempStreak = 0;
            for (int d = 1; d <= daysInMonth; d++) {
                if (days.contains(d)) {
                    tempStreak++;
                    bestStreak = Math.max(bestStreak, tempStreak);
                } else {
                    tempStreak = 0;
                }
            }

            int pct = daysInMonth > 0 ? (completed * 100 / daysInMonth) : 0;
            stats.put(goal.getId(), new int[]{currentStreak, bestStreak, completed, pct});
        }
        return stats;
    }

    // ── MOOD ──────────────────────────────────────────────────────────────────

    public void setMood(int year, int month, int day, String mood) {
        try {
            PreparedStatement ps = getConn().prepareStatement(
                "INSERT INTO daily_mood (year, month, day, mood) VALUES (?,?,?,?) " +
                "ON CONFLICT(year,month,day) DO UPDATE SET mood=excluded.mood"
            );
            ps.setInt(1, year); ps.setInt(2, month);
            ps.setInt(3, day); ps.setString(4, mood);
            ps.executeUpdate(); ps.close();
        } catch (SQLException e) {
            LOGGER.severe("setMood: " + e.getMessage());
        }
    }

    public Map<Integer, String> getMoodsForMonth(int year, int month) {
        Map<Integer, String> moods = new HashMap<>();
        try {
            PreparedStatement ps = getConn().prepareStatement(
                "SELECT day, mood FROM daily_mood WHERE year=? AND month=?"
            );
            ps.setInt(1, year); ps.setInt(2, month);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                moods.put(rs.getInt("day"), rs.getString("mood"));
            }
            rs.close(); ps.close();
        } catch (SQLException e) {
            LOGGER.severe("getMoodsForMonth: " + e.getMessage());
        }
        return moods;
    }

    public Map<String, Integer> getMoodSummaryForMonth(int year, int month) {
        Map<String, Integer> summary = new HashMap<>();
        Map<Integer, String> moods = getMoodsForMonth(year, month);
        for (String mood : moods.values()) {
            summary.merge(mood, 1, Integer::sum);
        }
        return summary;
    }

    // ── MONTHLY COMPLETION STATS ──────────────────────────────────────────────

    public int[] getDailyTotals(int year, int month) {
        java.time.YearMonth ym = java.time.YearMonth.of(year, month);
        int daysInMonth = ym.lengthOfMonth();
        int[] completed = new int[daysInMonth + 1];
        int[] notCompleted = new int[daysInMonth + 1];

        List<Goal> goals = getAllActiveGoals();
        int totalGoals = goals.size();
        Map<Integer, List<Integer>> completions = getCompletionsForMonth(year, month);

        for (int d = 1; d <= daysInMonth; d++) {
            int comp = 0;
            for (Goal g : goals) {
                List<Integer> days = completions.getOrDefault(g.getId(), new ArrayList<>());
                if (days.contains(d)) comp++;
            }
            completed[d] = comp;
            notCompleted[d] = totalGoals - comp;
        }
        return completed; // caller can derive not-completed from goals.size()
    }

    public int getTotalGoalCount() {
        return getAllActiveGoals().size();
    }
}
