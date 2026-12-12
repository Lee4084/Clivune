package com.example.clivune.data;

import androidx.annotation.NonNull;
import androidx.room.*;
import java.util.List;

@Database(entities = {JournalDatabase.FilmRow.class, JournalDatabase.ViewingRow.class, JournalDatabase.DraftRow.class, JournalDatabase.WatchRow.class}, version = 2, exportSchema = false)
public abstract class JournalDatabase extends RoomDatabase {
    public abstract Store store();
    @Entity(tableName = "watchlist")
    public static class WatchRow {
        @PrimaryKey @NonNull public String id = "";
        @NonNull public String payload = "";
    }
    @Entity(tableName = "films")
    public static class FilmRow {
        @PrimaryKey @NonNull public String id = "";
        @NonNull public String payload = "";
    }
    @Entity(tableName = "viewings", foreignKeys = @ForeignKey(entity = FilmRow.class, parentColumns = "id", childColumns = "filmId", onDelete = ForeignKey.CASCADE), indices = @Index("filmId"))
    public static class ViewingRow {
        @PrimaryKey @NonNull public String id = "";
        @NonNull public String filmId = "";
        @NonNull public String payload = "";
    }
    @Entity(tableName = "draft")
    public static class DraftRow {
        @PrimaryKey public int id = 1;
        @NonNull public String payload = "";
    }
    @Dao public interface Store {
        @Query("SELECT * FROM watchlist") List<WatchRow> watchlist();
        @Insert(onConflict = OnConflictStrategy.REPLACE) void putWatchlist(List<WatchRow> rows);
        @Query("DELETE FROM watchlist") void clearWatchlist();
        @Query("SELECT * FROM films") List<FilmRow> films();
        @Query("SELECT * FROM viewings") List<ViewingRow> viewings();
        @Query("SELECT * FROM draft LIMIT 1") DraftRow draft();
        @Insert(onConflict = OnConflictStrategy.REPLACE) void putFilms(List<FilmRow> rows);
        @Insert(onConflict = OnConflictStrategy.REPLACE) void putViewings(List<ViewingRow> rows);
        @Insert(onConflict = OnConflictStrategy.REPLACE) void putDraft(DraftRow row);
        @Query("DELETE FROM films") void clearFilms();
        @Query("DELETE FROM viewings") void clearViewings();
        @Query("DELETE FROM draft") void clearDraft();
    }
}
