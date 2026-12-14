package com.coderpage.mine.app.tally.module.day;

import android.app.Activity;
import android.app.Application;
import android.app.DatePickerDialog;
import android.arch.lifecycle.Lifecycle;
import android.arch.lifecycle.LifecycleObserver;
import android.arch.lifecycle.LifecycleOwner;
import android.arch.lifecycle.LiveData;
import android.arch.lifecycle.MutableLiveData;
import android.arch.lifecycle.OnLifecycleEvent;
import android.content.Intent;
import android.databinding.ObservableBoolean;
import android.databinding.ObservableField;

import com.coderpage.base.common.Callback;
import com.coderpage.base.common.IError;
import com.coderpage.base.utils.ResUtils;
import com.coderpage.framework.BaseViewModel;
import com.coderpage.mine.R;
import com.coderpage.mine.app.tally.common.utils.TallyUtils;
import com.coderpage.mine.app.tally.eventbus.EventRecordAdd;
import com.coderpage.mine.app.tally.eventbus.EventRecordDelete;
import com.coderpage.mine.app.tally.eventbus.EventRecordUpdate;
import com.coderpage.mine.app.tally.persistence.model.Record;
import com.coderpage.mine.app.tally.utils.DateUtils;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * @author lc.
 * @since 0.6.3
 *
 * 日账单页 ViewModel
 */
public class DayRecordsViewModel extends BaseViewModel implements LifecycleObserver {

    public static final String EXTRA_TIME_MILLIS = "extra_time_millis";
    public static final String EXTRA_YEAR = "extra_year";
    public static final String EXTRA_MONTH = "extra_month";
    public static final String EXTRA_DAY = "extra_day";

    /** 当前选中日期的开始时间 */
    private long mSelectedDayStartTime;

    /** 日期标题，今天、昨天或者具体日期 */
    private ObservableField<String> mDateText = new ObservableField<>();
    /** 完整日期和星期 */
    private ObservableField<String> mDateDescription = new ObservableField<>();
    /** 当日支出总额 */
    private ObservableField<String> mExpenseText = new ObservableField<>();
    /** 当日收入总额 */
    private ObservableField<String> mIncomeText = new ObservableField<>();
    /** 当日记录数量 */
    private ObservableField<String> mRecordCountText = new ObservableField<>();
    /** 是否可以切换到后一天 */
    private ObservableBoolean mCanGoNext = new ObservableBoolean(false);
    /** 当日是否没有记录 */
    private ObservableBoolean mEmpty = new ObservableBoolean(true);

    /** 当日账单列表 */
    private MutableLiveData<List<Object>> mRecordList = new MutableLiveData<>();

    private DayRecordsRepository mRepository;

    public DayRecordsViewModel(Application application) {
        super(application);
        mRepository = new DayRecordsRepository();
    }

    public ObservableField<String> getDateText() {
        return mDateText;
    }

    public ObservableField<String> getDateDescription() {
        return mDateDescription;
    }

    public ObservableField<String> getExpenseText() {
        return mExpenseText;
    }

    public ObservableField<String> getIncomeText() {
        return mIncomeText;
    }

    public ObservableField<String> getRecordCountText() {
        return mRecordCountText;
    }

    public ObservableBoolean getCanGoNext() {
        return mCanGoNext;
    }

    public ObservableBoolean getEmpty() {
        return mEmpty;
    }

    LiveData<List<Object>> getRecordList() {
        return mRecordList;
    }

    /** 前一天点击 */
    public void onPreviousDayClick() {
        moveDay(-1);
    }

    /** 后一天点击 */
    public void onNextDayClick() {
        if (!mCanGoNext.get()) {
            return;
        }
        moveDay(1);
    }

    /** 日期点击，选择要查看的日期 */
    public void onSelectDateClick(Activity activity) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mSelectedDayStartTime);
        DatePickerDialog dialog = new DatePickerDialog(activity,
                (view, year, month, dayOfMonth) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(Calendar.YEAR, year);
                    selected.set(Calendar.MONTH, month);
                    selected.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    setDate(selected.getTimeInMillis());
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void moveDay(int offset) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mSelectedDayStartTime);
        calendar.add(Calendar.DAY_OF_MONTH, offset);
        setDate(calendar.getTimeInMillis());
    }

    private void setDate(long timeMillis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timeMillis);
        resetTimeToDayStart(calendar);

        // 未来日期没有账单，限制在今天
        long todayStartTime = DateUtils.todayStartUnixTime();
        if (calendar.getTimeInMillis() > todayStartTime) {
            calendar.setTimeInMillis(todayStartTime);
        }

        mSelectedDayStartTime = calendar.getTimeInMillis();
        updateDateText();
        loadRecords();
    }

    private void updateDateText() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mSelectedDayStartTime);

        long todayStartTime = DateUtils.todayStartUnixTime();
        Calendar yesterday = Calendar.getInstance();
        yesterday.setTimeInMillis(todayStartTime);
        yesterday.add(Calendar.DAY_OF_MONTH, -1);

        if (mSelectedDayStartTime == todayStartTime) {
            mDateText.set(ResUtils.getString(getApplication(), R.string.date_format_today));
        } else if (mSelectedDayStartTime == yesterday.getTimeInMillis()) {
            mDateText.set(ResUtils.getString(getApplication(), R.string.date_format_yesterday));
        } else {
            String dateFormat = ResUtils.getString(getApplication(), R.string.date_format_m_d);
            mDateText.set(new SimpleDateFormat(dateFormat, Locale.getDefault())
                    .format(new Date(mSelectedDayStartTime)));
        }

        String fullDateFormat = ResUtils.getString(getApplication(), R.string.date_format_y_m_d_week);
        mDateDescription.set(new SimpleDateFormat(fullDateFormat, Locale.CHINA)
                .format(new Date(mSelectedDayStartTime)));
        mCanGoNext.set(mSelectedDayStartTime < todayStartTime);
    }

    private void loadRecords() {
        final long dayStartTime = mSelectedDayStartTime;
        Calendar endCalendar = Calendar.getInstance();
        endCalendar.setTimeInMillis(dayStartTime);
        endCalendar.set(Calendar.HOUR_OF_DAY, 23);
        endCalendar.set(Calendar.MINUTE, 59);
        endCalendar.set(Calendar.SECOND, 59);
        endCalendar.set(Calendar.MILLISECOND, 999);
        long dayEndTime = endCalendar.getTimeInMillis();

        mRepository.queryRecords(dayStartTime, dayEndTime, new Callback<List<Record>, IError>() {
            @Override
            public void success(List<Record> recordList) {
                // 连续切换日期时，丢弃已经过期的查询结果
                if (dayStartTime != mSelectedDayStartTime) {
                    return;
                }
                displayRecords(recordList);
            }

            @Override
            public void failure(IError error) {
                if (dayStartTime != mSelectedDayStartTime) {
                    return;
                }
                showToastShort(error.msg());
            }
        });
    }

    private void displayRecords(List<Record> recordList) {
        double expenseTotal = 0;
        double incomeTotal = 0;
        int recordCount = 0;
        List<Object> displayList = new ArrayList<>();

        if (recordList != null) {
            for (Record record : recordList) {
                if (record.getType() == Record.TYPE_EXPENSE) {
                    expenseTotal += record.getAmount();
                } else if (record.getType() == Record.TYPE_INCOME) {
                    incomeTotal += record.getAmount();
                }
                recordCount++;
                displayList.add(record);
            }
        }

        mExpenseText.set("¥" + TallyUtils.formatDisplayMoney(expenseTotal));
        mIncomeText.set("¥" + TallyUtils.formatDisplayMoney(incomeTotal));
        mRecordCountText.set(ResUtils.getString(getApplication(),
                R.string.tally_day_record_count_format, recordCount));
        mEmpty.set(displayList.isEmpty());
        mRecordList.setValue(displayList);
    }

    private void resetTimeToDayStart(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_CREATE)
    public void onCreate(LifecycleOwner owner) {
        Intent intent = ((Activity) owner).getIntent();
        long timeMillis = intent.getLongExtra(EXTRA_TIME_MILLIS, 0);
        if (timeMillis <= 0) {
            int year = intent.getIntExtra(EXTRA_YEAR, -1);
            int month = intent.getIntExtra(EXTRA_MONTH, -1);
            int day = intent.getIntExtra(EXTRA_DAY, -1);
            if (year > 0 && month > 0 && day > 0) {
                Calendar calendar = Calendar.getInstance();
                calendar.set(Calendar.YEAR, year);
                calendar.set(Calendar.MONTH, month - 1);
                calendar.set(Calendar.DAY_OF_MONTH, day);
                timeMillis = calendar.getTimeInMillis();
            }
        }
        if (timeMillis <= 0) {
            timeMillis = System.currentTimeMillis();
        }
        setDate(timeMillis);

        EventBus.getDefault().register(this);
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    public void onDestroy(LifecycleOwner owner) {
        EventBus.getDefault().unregister(this);
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEventRecordAdd(EventRecordAdd event) {
        loadRecords();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEventRecordUpdate(EventRecordUpdate event) {
        loadRecords();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEventRecordDelete(EventRecordDelete event) {
        loadRecords();
    }
}
