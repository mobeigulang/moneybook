package com.mbgl.ledger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mbgl.ledger.data.Store
import com.mbgl.ledger.data.Txn
import com.mbgl.ledger.data.TxnType
import com.mbgl.ledger.ui.AccountsScreen
import com.mbgl.ledger.ui.AddTxnScreen
import com.mbgl.ledger.ui.AdvancedScreen
import com.mbgl.ledger.ui.AppColors
import com.mbgl.ledger.ui.BudgetScreen
import com.mbgl.ledger.ui.CategoriesScreen
import com.mbgl.ledger.ui.HomeScreen
import com.mbgl.ledger.ui.LedgersScreen
import com.mbgl.ledger.ui.MineScreen
import com.mbgl.ledger.ui.MoneyBookTheme
import com.mbgl.ledger.ui.RecordsScreen
import com.mbgl.ledger.ui.StatsScreen
import com.mbgl.ledger.ui.VipScreen

/** 底部导航的四个主页面。 */
enum class Tab(val label: String, val emoji: String) {
    HOME("首页", "🏠"),
    RECORDS("账单", "🧾"),
    STATS("统计", "📊"),
    MINE("我的", "👤")
}

/** 二级页面。 */
enum class Page {
    LEDGERS, CATEGORIES, ACCOUNTS, BUDGET, VIP, ADVANCED
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store.init(this)
        setContent {
            val data = store.data
            MoneyBookTheme(
                themeIndex = data.settings.themeIndex,
                darkMode = data.settings.darkMode
            ) {
                AppRoot(store)
            }
        }
    }
}

@Composable
private fun AppRoot(store: Store) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var page by remember { mutableStateOf<Page?>(null) }
    var addOpen by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<String?>(null) }
    var addType by remember { mutableStateOf(TxnType.EXPENSE) }

    val openAdd: (TxnType) -> Unit = { type ->
        addType = type
        editId = null
        addOpen = true
    }
    val openEdit: (Txn) -> Unit = { txn ->
        addType = txn.type
        editId = txn.id
        addOpen = true
    }
    val openVip: () -> Unit = { page = Page.VIP }

    // 记一笔 / 编辑流水（全屏）
    if (addOpen) {
        val existing = editId?.let { id -> store.data.txns.firstOrNull { it.id == id } }
        BackHandler { addOpen = false }
        AddTxnScreen(
            existing = existing,
            defaultType = addType,
            onClose = {
                addOpen = false
                editId = null
            }
        )
        return
    }

    val currentPage = page
    if (currentPage != null) {
        BackHandler { page = null }
        when (currentPage) {
            Page.LEDGERS -> LedgersScreen(onBack = { page = null }, onOpenVip = openVip)
            Page.CATEGORIES -> CategoriesScreen(onBack = { page = null })
            Page.ACCOUNTS -> AccountsScreen(onBack = { page = null })
            Page.BUDGET -> BudgetScreen(onBack = { page = null }, onOpenVip = openVip)
            Page.VIP -> VipScreen(onBack = { page = null })
            Page.ADVANCED -> AdvancedScreen(onBack = { page = null })
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
        ) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    onAdd = openAdd,
                    onEdit = openEdit,
                    onOpenBudget = { page = Page.BUDGET },
                    onOpenLedgers = { page = Page.LEDGERS },
                    onOpenVip = openVip,
                    onOpenStats = { tab = Tab.STATS },
                    onOpenRecords = { tab = Tab.RECORDS }
                )
                Tab.RECORDS -> RecordsScreen(onEdit = openEdit)
                Tab.STATS -> StatsScreen(
                    onOpenAdvanced = { page = Page.ADVANCED },
                    onOpenVip = openVip
                )
                Tab.MINE -> MineScreen(
                    onOpenLedgers = { page = Page.LEDGERS },
                    onOpenCategories = { page = Page.CATEGORIES },
                    onOpenAccounts = { page = Page.ACCOUNTS },
                    onOpenBudget = { page = Page.BUDGET },
                    onOpenVip = openVip,
                    onOpenAdvanced = { page = Page.ADVANCED }
                )
            }
        }

        BottomBar(
            tab = tab,
            onTab = { tab = it },
            onAdd = { openAdd(TxnType.EXPENSE) }
        )
    }
}

@Composable
private fun BottomBar(tab: Tab, onTab: (Tab) -> Unit, onAdd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.card)
            .navigationBarsPadding()
            .height(58.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomItem(Tab.HOME, tab, onTab, Modifier.weight(1f))
        BottomItem(Tab.RECORDS, tab, onTab, Modifier.weight(1f))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable { onAdd() },
                contentAlignment = Alignment.Center
            ) {
                Text("＋", fontSize = 24.sp, color = Color.White)
            }
        }
        BottomItem(Tab.STATS, tab, onTab, Modifier.weight(1f))
        BottomItem(Tab.MINE, tab, onTab, Modifier.weight(1f))
    }
}

@Composable
private fun BottomItem(
    item: Tab,
    current: Tab,
    onTab: (Tab) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = item == current
    val color = if (selected) MaterialTheme.colorScheme.primary else AppColors.textTertiary
    Column(
        modifier = modifier
            .clickable { onTab(item) }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = item.emoji, fontSize = 18.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = item.label,
            fontSize = 10.sp,
            color = color
        )
    }
}
