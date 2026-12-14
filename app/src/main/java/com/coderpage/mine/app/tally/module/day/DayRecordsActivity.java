package com.coderpage.mine.app.tally.module.day;

import android.app.Activity;
import android.arch.lifecycle.ViewModelProviders;
import android.content.Intent;
import android.databinding.DataBindingUtil;
import android.os.Bundle;
import android.support.annotation.Nullable;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.view.View;

import com.coderpage.mine.R;
import com.coderpage.mine.app.tally.module.records.RecordsAdapter;
import com.coderpage.mine.ui.BaseActivity;

import java.util.Calendar;

/**
 * @author lc.
 * @since 0.6.3
 *
 * 日账单页。展示某一天的收入、支出汇总和全部记录
 */
public class DayRecordsActivity extends BaseActivity {

    private DayRecordsActivityBinding mBinding;
    private DayRecordsViewModel mViewModel;
    private RecordsAdapter mAdapter;
    private View mEmptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mBinding = DataBindingUtil.setContentView(this, R.layout.tally_module_day_activity);
        mViewModel = ViewModelProviders.of(this).get(DayRecordsViewModel.class);
        getLifecycle().addObserver(mViewModel);

        initView();
        subscribeUi();
    }

    @Override
    public void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        setToolbarAsBack(v -> finish());
        setToolbarTitle(R.string.tally_toolbar_title_day_records);
    }

    /**
     * 打开指定日期的日账单
     *
     * @param activity   activity
     * @param timeMillis 日期时间戳
     */
    public static void open(Activity activity, long timeMillis) {
        Intent intent = new Intent(activity, DayRecordsActivity.class);
        intent.putExtra(DayRecordsViewModel.EXTRA_TIME_MILLIS, timeMillis);
        activity.startActivity(intent);
    }

    /**
     * 打开指定日期的日账单
     *
     * @param activity activity
     * @param year     年
     * @param month    月 1~12
     * @param day      日
     */
    public static void open(Activity activity, int year, int month, int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.YEAR, year);
        calendar.set(Calendar.MONTH, month - 1);
        calendar.set(Calendar.DAY_OF_MONTH, day);
        open(activity, calendar.getTimeInMillis());
    }

    private void initView() {
        mBinding.setActivity(this);
        mBinding.setVm(mViewModel);

        RecyclerView recyclerView = mBinding.recyclerView;
        mAdapter = new RecordsAdapter(this, true);
        recyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        recyclerView.setAdapter(mAdapter);
        mEmptyView = mBinding.tvEmpty;
    }

    private void subscribeUi() {
        mViewModel.getRecordList().observe(this, recordList -> {
            if (recordList == null) {
                return;
            }
            mAdapter.setDataList(recordList);
            mEmptyView.setVisibility(recordList.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }
}
