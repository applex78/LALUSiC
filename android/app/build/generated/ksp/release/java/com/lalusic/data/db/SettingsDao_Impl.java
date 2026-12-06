package com.lalusic.data.db;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class SettingsDao_Impl implements SettingsDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<AppSettingsEntity> __insertionAdapterOfAppSettingsEntity;

  public SettingsDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfAppSettingsEntity = new EntityInsertionAdapter<AppSettingsEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `app_settings` (`key`,`theme`,`accentColor`,`shuffleEnabled`,`repeatMode`,`playbackSpeed`,`sleepTimer`,`excludedFolders`,`hasCompletedOnboarding`,`eqPreset`,`bassBoostEnabled`,`virtualizerEnabled`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AppSettingsEntity entity) {
        statement.bindString(1, entity.getKey());
        statement.bindString(2, entity.getTheme());
        statement.bindString(3, entity.getAccentColor());
        final int _tmp = entity.getShuffleEnabled() ? 1 : 0;
        statement.bindLong(4, _tmp);
        statement.bindLong(5, entity.getRepeatMode());
        statement.bindDouble(6, entity.getPlaybackSpeed());
        statement.bindLong(7, entity.getSleepTimer());
        statement.bindString(8, entity.getExcludedFolders());
        final int _tmp_1 = entity.getHasCompletedOnboarding() ? 1 : 0;
        statement.bindLong(9, _tmp_1);
        statement.bindString(10, entity.getEqPreset());
        final int _tmp_2 = entity.getBassBoostEnabled() ? 1 : 0;
        statement.bindLong(11, _tmp_2);
        final int _tmp_3 = entity.getVirtualizerEnabled() ? 1 : 0;
        statement.bindLong(12, _tmp_3);
      }
    };
  }

  @Override
  public Object upsert(final AppSettingsEntity settings,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfAppSettingsEntity.insert(settings);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<AppSettingsEntity> observe() {
    final String _sql = "SELECT * FROM app_settings WHERE key = 'settings'";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"app_settings"}, new Callable<AppSettingsEntity>() {
      @Override
      @Nullable
      public AppSettingsEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfKey = CursorUtil.getColumnIndexOrThrow(_cursor, "key");
          final int _cursorIndexOfTheme = CursorUtil.getColumnIndexOrThrow(_cursor, "theme");
          final int _cursorIndexOfAccentColor = CursorUtil.getColumnIndexOrThrow(_cursor, "accentColor");
          final int _cursorIndexOfShuffleEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "shuffleEnabled");
          final int _cursorIndexOfRepeatMode = CursorUtil.getColumnIndexOrThrow(_cursor, "repeatMode");
          final int _cursorIndexOfPlaybackSpeed = CursorUtil.getColumnIndexOrThrow(_cursor, "playbackSpeed");
          final int _cursorIndexOfSleepTimer = CursorUtil.getColumnIndexOrThrow(_cursor, "sleepTimer");
          final int _cursorIndexOfExcludedFolders = CursorUtil.getColumnIndexOrThrow(_cursor, "excludedFolders");
          final int _cursorIndexOfHasCompletedOnboarding = CursorUtil.getColumnIndexOrThrow(_cursor, "hasCompletedOnboarding");
          final int _cursorIndexOfEqPreset = CursorUtil.getColumnIndexOrThrow(_cursor, "eqPreset");
          final int _cursorIndexOfBassBoostEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "bassBoostEnabled");
          final int _cursorIndexOfVirtualizerEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "virtualizerEnabled");
          final AppSettingsEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpKey;
            _tmpKey = _cursor.getString(_cursorIndexOfKey);
            final String _tmpTheme;
            _tmpTheme = _cursor.getString(_cursorIndexOfTheme);
            final String _tmpAccentColor;
            _tmpAccentColor = _cursor.getString(_cursorIndexOfAccentColor);
            final boolean _tmpShuffleEnabled;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfShuffleEnabled);
            _tmpShuffleEnabled = _tmp != 0;
            final int _tmpRepeatMode;
            _tmpRepeatMode = _cursor.getInt(_cursorIndexOfRepeatMode);
            final float _tmpPlaybackSpeed;
            _tmpPlaybackSpeed = _cursor.getFloat(_cursorIndexOfPlaybackSpeed);
            final long _tmpSleepTimer;
            _tmpSleepTimer = _cursor.getLong(_cursorIndexOfSleepTimer);
            final String _tmpExcludedFolders;
            _tmpExcludedFolders = _cursor.getString(_cursorIndexOfExcludedFolders);
            final boolean _tmpHasCompletedOnboarding;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfHasCompletedOnboarding);
            _tmpHasCompletedOnboarding = _tmp_1 != 0;
            final String _tmpEqPreset;
            _tmpEqPreset = _cursor.getString(_cursorIndexOfEqPreset);
            final boolean _tmpBassBoostEnabled;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfBassBoostEnabled);
            _tmpBassBoostEnabled = _tmp_2 != 0;
            final boolean _tmpVirtualizerEnabled;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfVirtualizerEnabled);
            _tmpVirtualizerEnabled = _tmp_3 != 0;
            _result = new AppSettingsEntity(_tmpKey,_tmpTheme,_tmpAccentColor,_tmpShuffleEnabled,_tmpRepeatMode,_tmpPlaybackSpeed,_tmpSleepTimer,_tmpExcludedFolders,_tmpHasCompletedOnboarding,_tmpEqPreset,_tmpBassBoostEnabled,_tmpVirtualizerEnabled);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
