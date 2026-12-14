package com.coderpage.mine.app.tally.module.day;

import com.coderpage.base.common.Callback;
import com.coderpage.base.common.IError;
import com.coderpage.concurrency.MineExecutors;
import com.coderpage.mine.app.tally.persistence.model.Record;
import com.coderpage.mine.app.tally.persistence.sql.TallyDatabase;

import java.util.List;

/**
 * @author lc.
 * @since 0.6.3
 *
 * 日账单数据源
 */
class DayRecordsRepository {

    /**
     * 查询指定时间区间内的全部记录
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param callback  回调
     */
    void queryRecords(long startTime, long endTime, Callback<List<Record>, IError> callback) {
        MineExecutors.ioExecutor().execute(() -> {
            List<Record> recordList = TallyDatabase.getInstance().recordDao()
                    .queryAll(startTime, endTime, Integer.MAX_VALUE, 0);
            MineExecutors.executeOnUiThread(() -> callback.success(recordList));
        });
    }
}
