<script setup>
import { computed, nextTick, onMounted, ref } from "vue";
import {
  ArrowDown,
  ChatDotRound,
  Collection,
  CreditCard,
  DataAnalysis,
  Document,
  Goods,
  House,
  MagicStick,
  Refresh,
  Search,
  Service,
  Setting,
  ShoppingCart,
  Star,
  Tickets,
  User,
  Wallet,
} from "@element-plus/icons-vue";
import { demoApi, shopApi } from "./api";
import LoginPage from "./components/LoginPage.vue";
import "./login.css";
import "./reference.css";
import "./admin-reference.css";
import "./model-config.css";
import "./product-detail.css";
import "./layout-overrides.css";
import AdminReference from "./components/AdminReference.vue";
import ProductDetailManagement from "./components/ProductDetailManagement.vue";
import OrderManagement from "./components/OrderManagement.vue";
import ReviewManagement from "./components/ReviewManagement.vue";
import AfterSaleManagement from "./components/AfterSaleManagement.vue";
import ModelConfigManagement from "./components/ModelConfigManagement.vue";
import PromptManagement from "./components/PromptManagement.vue";
import ToolDebugManagement from "./components/ToolDebugManagement.vue";
import FunctionToolManagement from "./components/FunctionToolManagement.vue";
import KnowledgeBaseManagement from "./components/KnowledgeBaseManagement.vue";
import KnowledgeChunksManagement from "./components/KnowledgeChunksManagement.vue";
import EmbeddingSearchManagement from "./components/EmbeddingSearchManagement.vue";
import AgentTaskManagement from "./components/AgentTaskManagement.vue";
import AgentRunManagement from "./components/AgentRunManagement.vue";
import AgentStepManagement from "./components/AgentStepManagement.vue";
import AIRecommendationManagement from "./components/AIRecommendationManagement.vue";
import AIProductQAManagement from "./components/AIProductQAManagement.vue";
import AIReviewAnalysisManagement from "./components/AIReviewAnalysisManagement.vue";
import AIGrowthReportManagement from "./components/AIGrowthReportManagement.vue";
import ProductDetailPage from "./components/ProductDetailPage.vue";
import GuideHistory from "./components/GuideHistory.vue";
import FavoritesPage from "./components/FavoritesPage.vue";
import CartPage from "./components/CartPage.vue";
import OrdersPage from "./components/OrdersPage.vue";
import WalletPage from "./components/WalletPage.vue";
import AccountPage from "./components/AccountPage.vue";

const hasToken = Boolean(localStorage.getItem("aidaogou_token")),
  storedRole = localStorage.getItem("aidaogou_role") || "USER";
const isAdminPath =
  location.pathname.startsWith("/admin") ||
  location.pathname.startsWith("/manager");
const initialRoute = location.pathname.startsWith("/login")
  ? "login"
  : isAdminPath
    ? hasToken && storedRole === "ADMIN"
      ? "admin-dashboard"
      : "login"
    : hasToken
      ? "guide"
      : "login";
const initialAdminSection =
  /\/manager\/(user|users|productCategory|category|categories|productBrand|brand|brands|productDetail|product-details|shopOrder|order|orders|shopReview|review|reviews|shopAfterSale|afterSale|after-sales|modelConfig|model-config|models|promptTemplate|prompt-templates|prompts|functionTool|function-tool|productToolDebug|product-tool-debug|businessToolDebug|business-tool-debug|agentTask|agent-task|agent-tasks|agentRun|agent-run|agent-runs|agentStep|agent-step|agent-steps|aiRecommend|ai-recommendations|aiQa|ai-qa|aiReviewAnalysis|ai-review-analysis|aiGrowthReport|ai-growth-reports|product|products)|\/admin\/(users|categories|brands|product-details|orders|reviews|after-sale-rules|after-sales|model-configs|models|prompt-templates|prompts|function-tools|product-tool-debug|business-tool-debug|agent-tasks|agent-runs|agent-steps|ai-recommendations|ai-qa|ai-review-analysis|ai-growth-reports|products)/.test(
    location.pathname,
  )
    ? location.pathname.includes("productBrand") ||
      /\/manager\/(brand|brands)/.test(location.pathname) ||
      /\/admin\/brands/.test(location.pathname)
      ? "brands"
      : location.pathname.includes("productCategory") ||
          location.pathname.includes("categor")
        ? "categories"
        : location.pathname.includes("shopOrder") ||
            /\/manager\/(order|orders)/.test(location.pathname) ||
            /\/admin\/orders/.test(location.pathname)
          ? "orders"
          : location.pathname.includes("shopReview") ||
              /\/manager\/(review|reviews)/.test(location.pathname) ||
              /\/admin\/reviews/.test(location.pathname)
            ? "reviews"
            : location.pathname.includes("shopAfterSale") ||
                location.pathname.includes("afterSale") ||
                location.pathname.includes("after-sales") ||
                /\/admin\/(after-sale-rules|after-sales)/.test(
                  location.pathname,
                )
              ? "after-sales"
              : location.pathname.includes("promptTemplate") ||
                  location.pathname.includes("prompt-template") ||
                  location.pathname.includes("prompts") ||
                  /\/admin\/prompt-templates/.test(location.pathname)
                ? "prompts"
                : location.pathname.includes("functionTool") ||
                    location.pathname.includes("function-tool") ||
                    /\/admin\/function-tools/.test(location.pathname)
                  ? "tools"
                  : location.pathname.includes("productToolDebug") ||
                      location.pathname.includes("product-tool-debug") ||
                      /\/admin\/product-tool-debug/.test(location.pathname)
                    ? "product-tool-debug"
                    : location.pathname.includes("businessToolDebug") ||
                        location.pathname.includes("business-tool-debug") ||
                        /\/admin\/business-tool-debug/.test(location.pathname)
                      ? "business-tool-debug"
                      : location.pathname.includes("agentTask") ||
                          location.pathname.includes("agent-task") ||
                          /\/admin\/agent-tasks/.test(location.pathname)
                        ? "agent-tasks"
                        : location.pathname.includes("agentRun") ||
                            location.pathname.includes("agent-run") ||
                            /\/admin\/agent-runs/.test(location.pathname)
                          ? "agent-runs"
                          : location.pathname.includes("agentStep") ||
                              location.pathname.includes("agent-step") ||
                              /\/admin\/agent-steps/.test(location.pathname)
                            ? "agent-steps"
                            : location.pathname.includes("aiRecommend") ||
                                location.pathname.includes("ai-recommend") ||
                                /\/admin\/ai-recommendations/.test(
                                  location.pathname,
                                )
                              ? "ai-recommendations"
                              : location.pathname.includes("aiQa") ||
                                  location.pathname.includes("ai-qa") ||
                                  /\/admin\/ai-qa/.test(location.pathname)
                                ? "ai-qa"
                                : location.pathname.includes(
                                      "aiReviewAnalysis",
                                    ) ||
                                    location.pathname.includes(
                                      "ai-review-analysis",
                                    ) ||
                                    /\/admin\/ai-review-analysis/.test(
                                      location.pathname,
                                    )
                                  ? "ai-review-analysis"
                                  : location.pathname.includes(
                                        "aiGrowthReport",
                                      ) ||
                                      location.pathname.includes(
                                        "ai-growth-report",
                                      ) ||
                                      /\/admin\/ai-growth-reports/.test(
                                        location.pathname,
                                      )
                                    ? "ai-growth-reports"
                                    : location.pathname.includes(
                                          "modelConfig",
                                        ) ||
                                        location.pathname.includes(
                                          "model-config",
                                        ) ||
                                        location.pathname.includes("models") ||
                                        /\/admin\/model-configs/.test(
                                          location.pathname,
                                        )
                                      ? "models"
                                      : location.pathname.includes(
                                            "productDetail",
                                          ) ||
                                          location.pathname.includes(
                                            "product-details",
                                          ) ||
                                          /\/admin\/product-details/.test(
                                            location.pathname,
                                          )
                                        ? "product-details"
                                        : location.pathname.includes(
                                              "product",
                                            ) ||
                                            /\/admin\/products/.test(
                                              location.pathname,
                                            )
                                          ? "products"
                                          : "users"
    : "dashboard";
const knowledgeInitialSection =
  /\/(manager|admin)\/(knowledge|knowledgeBase|knowledge-documents|knowledge-chunks|knowledgeChunk|productKnowledge|embedding|embeddingSearch|embedding-search)/.test(
    location.pathname,
  )
    ? location.pathname.includes("embedding")
      ? "embedding-search"
      : location.pathname.includes("chunk") ||
          location.pathname.includes("slice")
        ? "knowledge-chunks"
        : "knowledge-documents"
    : "";
const route = ref(initialRoute);
const loggedIn = ref(hasToken),
  loading = ref(false),
  userRole = ref(storedRole),
  adminLoginPending = ref(isAdminPath);
const need = ref(
    "想买一台适合大学生写代码和做笔记、预算 5000 元左右的轻薄笔记本",
  ),
  budget = ref(5000);
function readGuideHistory() {
  try {
    const value = JSON.parse(
      localStorage.getItem("aidaogou_guide_history") || "[]",
    );
    return Array.isArray(value) ? value : [];
  } catch {
    return [];
  }
}

function readFavoriteIds() {
  const value = localStorage.getItem("aidaogou_favorites");
  if (value === null) return null;
  try {
    const parsed = JSON.parse(value);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function readCart() {
  const value = localStorage.getItem("aidaogou_cart");
  if (value === null) return null;
  try {
    const parsed = JSON.parse(value);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function readOrders() {
  const value = localStorage.getItem("aidaogou_orders");
  if (value === null) return null;
  try {
    const parsed = JSON.parse(value);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

const guide = ref(null),
  guideHistory = ref(readGuideHistory()),
  question = ref(""),
  answer = ref(null);
const savedCart = readCart();
const cart = ref(savedCart || []);
const savedOrders = readOrders();
const orders = ref(savedOrders || []);
const savedFavoriteIds = readFavoriteIds();
const favorites = ref(savedFavoriteIds || []);
let favoritesSeeded = savedFavoriteIds !== null;
let historySeeded = guideHistory.value.length > 0;
let cartSeeded = savedCart !== null;
let ordersSeeded = savedOrders !== null;
const activeAdmin = ref(knowledgeInitialSection || initialAdminSection),
  keyword = ref(""),
  category = ref(""),
  selectedBrand = ref(""),
  products = ref([]),
  allProducts = ref([]),
  detail = ref(null),
  notice = ref("");
const backendReady = ref(false);
const adminMenuOpenGroupsKey = "aidaogou_admin_menu_open_groups_v2";
const adminMenuGroupKeys = [
  "commerce-management",
  "ai-config",
  "knowledge-base",
  "ai-operations",
];
function readAdminMenuOpenGroups() {
  try {
    const value = JSON.parse(
      localStorage.getItem(adminMenuOpenGroupsKey) || "null",
    );
    if (Array.isArray(value))
      return value.filter((key) => adminMenuGroupKeys.includes(key));
  } catch {
    // Ignore malformed persisted state and use the compact reference layout.
  }
  return ["ai-operations"];
}
const adminMenuOpenGroups = ref(readAdminMenuOpenGroups());
function persistAdminMenuOpenGroups() {
  localStorage.setItem(
    adminMenuOpenGroupsKey,
    JSON.stringify(adminMenuOpenGroups.value),
  );
}
function handleAdminMenuOpen(index) {
  if (adminMenuOpenGroups.value.includes(index)) return;
  adminMenuOpenGroups.value = [...adminMenuOpenGroups.value, index];
  persistAdminMenuOpenGroups();
}
function handleAdminMenuClose(index) {
  adminMenuOpenGroups.value = adminMenuOpenGroups.value.filter(
    (key) => key !== index,
  );
  persistAdminMenuOpenGroups();
}
function scrollActiveAdminMenuIntoView() {
  const menu = document.querySelector(".sidebar > .el-menu");
  const activeItem = menu?.querySelector(".el-menu-item.is-active");
  if (!menu || !activeItem) return;
  const menuRect = menu.getBoundingClientRect();
  const itemRect = activeItem.getBoundingClientRect();
  if (
    itemRect.top < menuRect.top + 48 ||
    itemRect.bottom > menuRect.bottom - 48
  )
    activeItem.scrollIntoView({ block: "center" });
}
onMounted(() => nextTick(scrollActiveAdminMenuIntoView));
const categories = [
  "编程开发",
  "运动鞋服",
  "护肤套装",
  "清洁电器",
  "手机通讯",
  "考试考证",
  "健身装备",
  "个护清洁",
  "厨房电器",
  "笔记本电脑",
  "职场成长",
  "耳机音箱",
  "智能穿戴",
];
const brands = computed(() =>
  [...new Set(products.value.map((p) => p.brand))].sort((a, b) =>
    a.localeCompare(b, "zh-CN"),
  ),
);
const adminMenus = [
  { key: "dashboard", label: "商城首页", icon: House },
  { key: "users", label: "用户管理", icon: User },
  { key: "categories", label: "商品分类", icon: Collection },
  { key: "brands", label: "商品品牌", icon: Tickets },
  { key: "products", label: "商品管理", icon: Goods },
  { key: "product-details", label: "商品详情与参数", icon: Document },
  { key: "orders", label: "订单管理", icon: CreditCard },
  { key: "reviews", label: "商品评价", icon: Star },
  { key: "after-sales", label: "售后规则", icon: Service },
  { key: "models", label: "AI 模型配置", icon: MagicStick },
  { key: "prompts", label: "Prompt 模板", icon: Document },
  { key: "tools", label: "Function Tool", icon: Service },
  { key: "product-tool-debug", label: "商品工具调试", icon: DataAnalysis },
  { key: "business-tool-debug", label: "业务工具调试", icon: DataAnalysis },
  { key: "knowledge-documents", label: "商品知识库", icon: Collection },
  { key: "knowledge-chunks", label: "商品知识切片", icon: Document },
  { key: "embedding-search", label: "Embedding 检索", icon: Search },
  { key: "agent-tasks", label: "AI智能导购任务", icon: Service },
  { key: "agent-runs", label: "Agent Run运行记录", icon: DataAnalysis },
  { key: "agent-steps", label: "Agent Step执行步骤", icon: DataAnalysis },
  { key: "ai-recommendations", label: "AI推荐商品", icon: Goods },
  { key: "ai-qa", label: "AI商品问答", icon: ChatDotRound },
  { key: "ai-review-analysis", label: "AI评价分析", icon: DataAnalysis },
  { key: "ai-growth-reports", label: "AI运营增长报告", icon: DataAnalysis },
];
const aiConfigKeys = [
  "models",
  "prompts",
  "tools",
  "product-tool-debug",
  "business-tool-debug",
];
const aiConfigMenus = adminMenus.filter((item) =>
  aiConfigKeys.includes(item.key),
);
const commerceKeys = [
  "users",
  "categories",
  "brands",
  "products",
  "product-details",
  "orders",
  "reviews",
  "after-sales",
];
const commerceMenus = adminMenus.filter((item) =>
  commerceKeys.includes(item.key),
);
const adminTopMenus = adminMenus.filter((item) => item.key === "dashboard");
const knowledgeKeys = [
  "knowledge-documents",
  "knowledge-chunks",
  "embedding-search",
];
const knowledgeMenus = adminMenus.filter((item) =>
  knowledgeKeys.includes(item.key),
);
const adminOperationMenus = adminMenus.filter((item) =>
  [
    "agent-tasks",
    "agent-runs",
    "agent-steps",
    "ai-recommendations",
    "ai-qa",
    "ai-review-analysis",
    "ai-growth-reports",
  ].includes(item.key),
);
const adminTitle = computed(() =>
  activeAdmin.value === "reviews"
    ? "商品评价管理"
    : activeAdmin.value === "after-sales"
      ? "售后规则管理"
      : adminMenus.find((m) => m.key === activeAdmin.value)?.label ||
        "管理后台",
);
const cartTotal = computed(() =>
  cart.value.reduce((sum, item) => sum + item.price * item.qty, 0),
);
const roleName = computed(() =>
  route.value.startsWith("admin")
    ? userRole.value === "ADMIN"
      ? "管理员"
      : "商城用户"
    : "商城用户",
);
function persistFavorites() {
  localStorage.setItem("aidaogou_favorites", JSON.stringify(favorites.value));
}
function seedDemoFavorites() {
  if (favoritesSeeded || !allProducts.value.length) return;
  favorites.value = [80, 81, 102].filter((id) =>
    allProducts.value.some((product) => product.id === id),
  );
  favoritesSeeded = true;
  persistFavorites();
}
function isFavorite(product) {
  return favorites.value.some((id) => String(id) === String(product?.id));
}
async function toggleFavorite(product) {
  if (!product) return;
  if (backendReady.value) {
    try {
      const result = await shopApi.toggleFavorite(product.id);
      if (result.favorite)
        favorites.value = [...new Set([...favorites.value, product.id])];
      else
        favorites.value = favorites.value.filter(
          (id) => String(id) !== String(product.id),
        );
      return;
    } catch (error) {
      notice.value = error.message || "收藏操作失败";
      setTimeout(() => {
        notice.value = "";
      }, 1800);
      return;
    }
  }
  if (isFavorite(product))
    favorites.value = favorites.value.filter(
      (id) => String(id) !== String(product.id),
    );
  else favorites.value = [...favorites.value, product.id];
  persistFavorites();
  notice.value = isFavorite(product) ? "已加入收藏" : "已取消收藏";
  setTimeout(() => {
    notice.value = "";
  }, 1800);
}
function removeFavorite(product) {
  toggleFavorite(product);
}
function persistCart() {
  localStorage.setItem("aidaogou_cart", JSON.stringify(cart.value));
}
function seedDemoCart() {
  if (cartSeeded || !allProducts.value.length) return;
  const seed = [
    { id: 80, qty: 1 },
    { id: 81, qty: 1 },
    { id: 102, qty: 2 },
    { id: 83, qty: 1 },
  ]
    .map(({ id, qty }) => {
      const product = allProducts.value.find((item) => item.id === id);
      return product ? { ...product, qty } : null;
    })
    .filter(Boolean);
  cart.value = seed;
  cartSeeded = true;
  persistCart();
}
async function updateCartQty({ id, qty }) {
  const item = cart.value.find((entry) => String(entry.id) === String(id));
  if (!item) return;
  item.qty = Math.max(
    1,
    Math.min(Number(qty || 1), Math.max(Number(item.stock || 0), 1)),
  );
  if (backendReady.value) {
    try {
      cart.value = await shopApi.updateCart(
        id,
        item.qty,
        item.selected !== false,
      );
    } catch (error) {
      notice.value = error.message || "更新购物车失败";
    }
  }
  persistCart();
}
async function removeCartItem(product) {
  if (backendReady.value) {
    try {
      await shopApi.removeCart(product.id);
    } catch (error) {
      notice.value = error.message || "移除购物车失败";
      return;
    }
  }
  cart.value = cart.value.filter(
    (item) => String(item.id) !== String(product.id),
  );
  persistCart();
  notice.value = "已从购物车移除";
  setTimeout(() => {
    notice.value = "";
  }, 1800);
}
async function removeSelectedCartItems(items) {
  if (backendReady.value) {
    try {
      await Promise.all(items.map((item) => shopApi.removeCart(item.id)));
    } catch (error) {
      notice.value = error.message || "删除购物车商品失败";
      return;
    }
  }
  const ids = new Set(items.map((item) => String(item.id)));
  cart.value = cart.value.filter((item) => !ids.has(String(item.id)));
  persistCart();
  notice.value = "已删除选中商品";
  setTimeout(() => {
    notice.value = "";
  }, 1800);
}
function persistOrders() {
  localStorage.setItem("aidaogou_orders", JSON.stringify(orders.value));
}
function makeOrderSnapshot(items, info = {}, orderNo = `OD${Date.now()}`) {
  const snapshotItems = items.map((item) => ({
    ...item,
    qty: Math.max(1, Number(item.qty || 1)),
    productNo:
      item.productNo || `SP20260626${String(item.id || "").padStart(4, "0")}`,
  }));
  return {
    orderNo,
    createdAt: new Date()
      .toLocaleString("zh-CN", { hour12: false })
      .replace(/\//g, "-"),
    status: "COMPLETED",
    receiver: info.receiver || "商城用户",
    phone: info.phone || "18800009999",
    address: info.address || "浙江省杭州市西湖区文三路 168 号",
    items: snapshotItems,
    totalQty: snapshotItems.reduce((sum, item) => sum + item.qty, 0),
    total: snapshotItems.reduce(
      (sum, item) => sum + Number(item.price || 0) * item.qty,
      0,
    ),
  };
}
function seedDemoOrders() {
  if (ordersSeeded || !allProducts.value.length) return;
  const product =
    allProducts.value.find((item) => item.id === 1) || allProducts.value[0];
  if (!product) return;
  const demoProduct = {
    ...product,
    name: "iPhone 16 Pro 256GB 智能手机",
    productNo: "P202606260004",
    qty: 1,
    reviewed: true,
  };
  const demoOrder = makeOrderSnapshot(
    [demoProduct],
    {
      receiver: "商城用户",
      phone: "18800009999",
      address: "浙江省杭州市西湖区文三路 168 号",
    },
    "OD20260626163000100",
  );
  demoOrder.createdAt = "2026-06-26 16:30:00";
  orders.value = [demoOrder];
  ordersSeeded = true;
  persistOrders();
}
async function checkoutSelected(items, info) {
  if (!items.length) {
    notice.value = "请先选择商品";
    setTimeout(() => {
      notice.value = "";
    }, 1800);
    return;
  }
  const total = items.reduce(
    (sum, item) =>
      sum + Number(item.price || 0) * Math.max(1, Number(item.qty || 1)),
    0,
  );
  if (backendReady.value) {
    try {
      const result = await shopApi.checkout(
        items.map((item) => item.id),
        info,
      );
      cart.value = await shopApi.cart();
      orders.value = await shopApi.orders();
      notice.value = `余额支付成功 ¥${Number(result.total).toFixed(2)}，订单已创建`;
    } catch (error) {
      notice.value = error.message || "提交订单失败";
    }
    setTimeout(() => {
      notice.value = "";
    }, 2200);
    return;
  }
  orders.value = [makeOrderSnapshot(items, info), ...orders.value].slice(0, 20);
  persistOrders();
  const ids = new Set(items.map((item) => String(item.id)));
  cart.value = cart.value.filter((item) => !ids.has(String(item.id)));
  persistCart();
  notice.value = `余额支付成功 ¥${total.toFixed(2)}，订单已创建`;
  setTimeout(() => {
    notice.value = "";
  }, 2200);
}
async function submitOrderReview(payload) {
  if (backendReady.value) {
    try {
      await shopApi.review(payload.orderItemId, payload);
      orders.value = await shopApi.orders();
      notice.value = "评价提交成功";
    } catch (error) {
      notice.value = error.message || "评价提交失败";
    }
    setTimeout(() => {
      notice.value = "";
    }, 1800);
    return;
  }
  const order = orders.value.find(
    (item) => String(item.orderNo) === String(payload?.orderNo),
  );
  const reviewedItem = order?.items?.find(
    (item) =>
      String(item.id) === String(payload?.itemId) &&
      (item.productNo ||
        `SP20260626${String(item.id || "").padStart(4, "0")}`) ===
        payload?.productNo,
  );
  if (!reviewedItem) return;
  reviewedItem.reviewed = true;
  reviewedItem.review = {
    rating: Number(payload.rating || 5),
    content: payload.content || "",
    images: payload.images || "",
    createdAt: new Date().toISOString(),
  };
  persistOrders();
  notice.value = "评价提交成功";
  setTimeout(() => {
    notice.value = "";
  }, 1800);
}

function makeHistoryRecord(
  needText,
  budgetValue,
  result,
  id = `guide-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
) {
  return {
    id,
    need: needText,
    budget: Number(budgetValue || 0),
    createdAt: new Date().toISOString(),
    itemCount: result?.items?.length || 0,
    guide: JSON.parse(JSON.stringify(result || {})),
  };
}
function persistGuideHistory() {
  localStorage.setItem(
    "aidaogou_guide_history",
    JSON.stringify(guideHistory.value),
  );
}
function seedDemoGuideHistory() {
  if (historySeeded || !products.value.length) return;
  const laptopItems = products.value
    .filter((p) => p.category === "笔记本电脑")
    .slice(0, 3);
  const earphoneItems = products.value
    .filter((p) => /耳机|音响/.test(p.category || ""))
    .slice(0, 3);
  const makeResult = (items, summary) => ({
    summary,
    items: items.map((p, index) => ({
      ...p,
      reason:
        index === 0
          ? "预算、用途与库存匹配度较高。"
          : "作为相近需求的高性价比备选。",
    })),
    steps: [
      { name: "理解购买需求", status: "success", duration: 182 },
      { name: "检索商品知识库", status: "success", duration: 341 },
      { name: "核验实时价格与库存", status: "success", duration: 96 },
      { name: "生成可解释推荐", status: "success", duration: 418 },
    ],
  });
  const first = makeHistoryRecord(
    "5000 元左右的轻薄办公本",
    5000,
    makeResult(laptopItems, "已结合预算、用途和库存完成推荐核验。"),
    "demo-guide-1",
  );
  first.createdAt = "2026-07-30T17:15:10";
  const second = makeHistoryRecord(
    "通勤用的降噪蓝牙耳机",
    1500,
    makeResult(earphoneItems, "已根据通勤场景和降噪需求完成推荐。"),
    "demo-guide-2",
  );
  second.createdAt = "2026-07-30T16:48:00";
  guideHistory.value = [first, second];
  historySeeded = true;
}
function restoreGuide(record) {
  if (!record?.guide) return;
  guide.value = record.guide;
  need.value = record.need || "";
  budget.value = Number(record.budget || 0);
  notice.value = "已恢复导购推荐";
  setTimeout(() => {
    notice.value = "";
  }, 1800);
}
async function searchProducts() {
  const filters = {
    keyword: keyword.value,
    category: category.value,
    brand: selectedBrand.value,
  };
  try {
    const [filtered, all] = await Promise.all([
      shopApi.products(filters),
      shopApi.products({}),
    ]);
    products.value = filtered;
    allProducts.value = all;
    backendReady.value = true;
    if (loggedIn.value) {
      const [favoriteProducts, remoteCart, remoteOrders] = await Promise.all([
        shopApi.favorites(),
        shopApi.cart(),
        shopApi.orders(),
      ]);
      favorites.value = favoriteProducts.map((item) => item.id);
      cart.value = remoteCart;
      orders.value = remoteOrders;
    }
  } catch (error) {
    backendReady.value = false;
    const [filtered, all] = await Promise.all([
      demoApi.products(filters),
      demoApi.products({}),
    ]);
    products.value = filtered;
    allProducts.value = all;
    seedDemoFavorites();
    seedDemoGuideHistory();
    seedDemoCart();
    seedDemoOrders();
  }
}
searchProducts();
async function runGuide() {
  loading.value = true;
  try {
    guide.value = backendReady.value
      ? await shopApi.guide(need.value, budget.value)
      : await demoApi.guide(need.value, budget.value);
    guideHistory.value = [
      makeHistoryRecord(need.value, budget.value, guide.value),
      ...guideHistory.value.filter((item) => item.need !== need.value),
    ].slice(0, 6);
    persistGuideHistory();
  } finally {
    loading.value = false;
  }
}
async function ask() {
  if (!question.value) return;
  answer.value = backendReady.value
    ? await shopApi.answer(question.value, detail.value?.id)
    : await demoApi.answer(question.value);
}
async function addCart(product) {
  const qty = Math.max(1, Number(product.qty || 1));
  if (backendReady.value) {
    try {
      cart.value = await shopApi.addCart(product.id, qty);
    } catch (error) {
      notice.value = error.message || "加入购物车失败";
      setTimeout(() => {
        notice.value = "";
      }, 1800);
      return;
    }
  } else {
    const found = cart.value.find((i) => i.id === product.id);
    if (found) found.qty += qty;
    else cart.value.push({ ...product, qty });
    cartSeeded = true;
    persistCart();
  }
  notice.value = "已加入购物车";
  setTimeout(() => (notice.value = ""), 1800);
}
function openProductDetail(product) {
  detail.value = product;
  question.value = "";
  answer.value = null;
  route.value = "product-detail";
}
function closeProductDetail() {
  detail.value = null;
  route.value = "home";
}
function closeDetail(visible) {
  if (!visible) detail.value = null;
}
function login(payload = {}) {
  loggedIn.value = true;
  userRole.value = payload.role || "USER";
  localStorage.setItem("aidaogou_role", userRole.value);
  searchProducts();
  if (adminLoginPending.value) {
    adminLoginPending.value = false;
    if (userRole.value === "ADMIN") {
      route.value = "admin-dashboard";
      notice.value = "管理员登录成功";
    } else notice.value = "请使用管理员账号进入管理后台";
  } else {
    route.value = "home";
    notice.value = "登录成功，欢迎回来";
  }
  setTimeout(() => (notice.value = ""), 1800);
}
function enterAdmin() {
  if (!loggedIn.value) {
    adminLoginPending.value = true;
    route.value = "login";
    return;
  }
  if (userRole.value !== "ADMIN") {
    notice.value = "请使用管理员账号登录后管理模型配置";
    setTimeout(() => (notice.value = ""), 1800);
    return;
  }
  route.value = "admin-dashboard";
}
function switchRole(command) {
  if (command === "admin") return enterAdmin();
  if (command === "account") {
    route.value = loggedIn.value ? "account" : "login";
    return;
  }
  if (command === "logout") {
    localStorage.removeItem("aidaogou_token");
    localStorage.removeItem("aidaogou_role");
    loggedIn.value = false;
    userRole.value = "USER";
    adminLoginPending.value = false;
    route.value = "login";
    return;
  }
  if (command === "shop") {
    adminLoginPending.value = false;
    route.value = loggedIn.value ? "home" : "login";
  }
}
function walletRecharged(entry) {
  notice.value = `充值成功 ¥${Number(entry?.amount || 0).toFixed(2)}`;
  setTimeout(() => {
    notice.value = "";
  }, 1800);
}
function pay() {
  if (!cart.value.length) return;
  notice.value = `余额支付成功 ¥${cartTotal.value.toFixed(2)}，订单已创建`;
  cart.value = [];
  localStorage.setItem("aidaogou_cart", "[]");
}
</script>

<template>
  <div v-if="notice" class="toast">{{ notice }}</div>
  <LoginPage v-if="route === 'login'" @success="login" />
  <template v-else-if="route.startsWith('admin')">
    <div class="admin-shell">
      <aside class="sidebar">
        <div class="brand">
          <span class="bot">🤖</span><b>AI 智能商城导购平台</b>
        </div>
        <el-menu
          :default-active="activeAdmin"
          :default-openeds="adminMenuOpenGroups"
          @open="handleAdminMenuOpen"
          @close="handleAdminMenuClose"
          @select="activeAdmin = $event"
          ><el-menu-item v-for="m in adminTopMenus" :key="m.key" :index="m.key"
            ><el-icon><component :is="m.icon" /></el-icon
            ><span>{{ m.label }}</span></el-menu-item
          ><el-sub-menu index="commerce-management"
            ><template #title
              ><el-icon><Goods /></el-icon><span>商城管理</span></template
            ><el-menu-item
              v-for="m in commerceMenus"
              :key="m.key"
              :index="m.key"
              ><el-icon><component :is="m.icon" /></el-icon
              ><span>{{ m.label }}</span></el-menu-item
            ></el-sub-menu
          ><el-sub-menu index="ai-config"
            ><template #title
              ><el-icon><Setting /></el-icon><span>AI 基础配置</span></template
            ><el-menu-item
              v-for="m in aiConfigMenus"
              :key="m.key"
              :index="m.key"
              ><el-icon><component :is="m.icon" /></el-icon
              ><span>{{ m.label }}</span></el-menu-item
            ></el-sub-menu
          ><el-sub-menu index="knowledge-base"
            ><template #title
              ><el-icon><Collection /></el-icon
              ><span>AI 知识库 (RAG)</span></template
            ><el-menu-item
              v-for="m in knowledgeMenus"
              :key="m.key"
              :index="m.key"
              ><el-icon><component :is="m.icon" /></el-icon
              ><span>{{ m.label }}</span></el-menu-item
            ></el-sub-menu
          ><el-sub-menu index="ai-operations"
            ><template #title
              ><el-icon><DataAnalysis /></el-icon
              ><span>AI 智能导购与运营</span></template
            ><el-menu-item
              v-for="m in adminOperationMenus"
              :key="m.key"
              :index="m.key"
              ><el-icon><component :is="m.icon" /></el-icon
              ><span>{{ m.label }}</span></el-menu-item
            ></el-sub-menu
          ></el-menu
        >
        <div class="admin-bottom">
          <el-button text @click="route = 'guide'">退出后台</el-button>
        </div>
      </aside>
      <main class="admin-main">
        <header class="admin-header">
          <el-breadcrumb
            ><el-breadcrumb-item>管理后台</el-breadcrumb-item
            ><el-breadcrumb-item>{{
              adminTitle
            }}</el-breadcrumb-item></el-breadcrumb
          >
          <div class="admin-header-actions">
            <el-dropdown trigger="click" @command="switchRole"
              ><span class="role-switcher admin-role-switcher"
                ><el-icon><User /></el-icon>{{ roleName
                }}<el-icon><ArrowDown /></el-icon></span
              ><template #dropdown
                ><el-dropdown-menu
                  ><el-dropdown-item command="shop">商城用户</el-dropdown-item
                  ><el-dropdown-item command="admin">管理端</el-dropdown-item
                  ><el-dropdown-item divided command="account"
                    >个人中心</el-dropdown-item
                  ><el-dropdown-item command="logout"
                    >退出登录</el-dropdown-item
                  ></el-dropdown-menu
                ></template
              ></el-dropdown
            ><el-button text>修改密码</el-button>
          </div>
        </header>
        <section class="admin-content">
          <AdminReference
            v-if="
              ['users', 'categories', 'brands', 'products'].includes(
                activeAdmin,
              )
            "
            :active="activeAdmin"
          /><AgentStepManagement
            v-else-if="activeAdmin === 'agent-steps'"
          /><AgentTaskManagement
            v-else-if="activeAdmin === 'agent-tasks'"
          /><AgentRunManagement
            v-else-if="activeAdmin === 'agent-runs'"
          /><AIRecommendationManagement
            v-else-if="activeAdmin === 'ai-recommendations'"
          /><AIProductQAManagement
            v-else-if="activeAdmin === 'ai-qa'"
          /><AIReviewAnalysisManagement
            v-else-if="activeAdmin === 'ai-review-analysis'"
          /><AIGrowthReportManagement
            v-else-if="activeAdmin === 'ai-growth-reports'"
          /><KnowledgeBaseManagement
            v-else-if="activeAdmin === 'knowledge-documents'"
          /><KnowledgeChunksManagement
            v-else-if="activeAdmin === 'knowledge-chunks'"
          /><EmbeddingSearchManagement
            v-else-if="activeAdmin === 'embedding-search'"
          /><ModelConfigManagement
            v-else-if="activeAdmin === 'models'"
          /><PromptManagement
            v-else-if="activeAdmin === 'prompts'"
          /><FunctionToolManagement
            v-else-if="activeAdmin === 'tools'"
          /><ToolDebugManagement
            v-else-if="activeAdmin === 'product-tool-debug'"
            mode="product"
          /><ToolDebugManagement
            v-else-if="activeAdmin === 'business-tool-debug'"
            mode="business"
          /><ProductDetailManagement
            v-else-if="activeAdmin === 'product-details'"
          /><OrderManagement
            v-else-if="activeAdmin === 'orders'"
          /><ReviewManagement
            v-else-if="activeAdmin === 'reviews'"
          /><AfterSaleManagement
            v-else-if="activeAdmin === 'after-sales'"
          /><template v-else-if="activeAdmin === 'dashboard'"
            ><section class="manager-welcome">
              <h1>您好，商城管理员</h1>
              <p>欢迎进入 AI 智能商城导购与运营增长系统</p>
            </section>
            <section class="manager-capabilities">
              <button
                class="capability-card"
                @click="activeAdmin = 'agent-tasks'"
              >
                <small>导购能力</small><strong>需求识别</strong></button
              ><button
                class="capability-card"
                @click="activeAdmin = 'knowledge-documents'"
              >
                <small>知识能力</small><strong>商品 RAG</strong></button
              ><button class="capability-card" @click="activeAdmin = 'tools'">
                <small>工具能力</small><strong>价格库存查询</strong></button
              ><button
                class="capability-card"
                @click="activeAdmin = 'ai-review-analysis'"
              >
                <small>运营能力</small><strong>评价洞察</strong>
              </button>
            </section>
            <div
              class="manager-workspace"
              aria-label="运营数据加载区域"
            ></div></template
          ><template v-else
            ><h1>{{ adminTitle }}</h1>
            <div class="panel empty-panel">
              <el-icon :size="42"
                ><component
                  :is="adminMenus.find((m) => m.key === activeAdmin)?.icon"
              /></el-icon>
              <h3>{{ adminTitle }}模块</h3>
              <p>
                该模块已预留完整
                API、权限与数据模型；演示版展示核心业务看板、RAG 与 Agent
                执行流。
              </p>
              <el-button type="primary">新增记录</el-button>
            </div></template
          >
        </section>
      </main>
    </div>
  </template>
  <template v-else>
    <header class="topbar">
      <button class="logo" @click="route = 'guide'">
        <span class="bot">🤖</span><b>AI 智能商城导购平台</b>
      </button>
      <nav>
        <button :class="{ active: route === 'home' }" @click="route = 'home'">
          商城首页</button
        ><button
          :class="{ active: route === 'guide' }"
          @click="route = 'guide'"
        >
          AI 智能导购</button
        ><button
          :class="{ active: route === 'favorites' }"
          @click="route = 'favorites'"
        >
          我的收藏</button
        ><button :class="{ active: route === 'cart' }" @click="route = 'cart'">
          购物车</button
        ><button
          :class="{ active: route === 'orders' }"
          @click="route = 'orders'"
        >
          我的订单</button
        ><button
          :class="{ active: route === 'account' }"
          @click="route = 'account'"
        >
          个人中心</button
        ><button
          :class="{ active: route === 'wallet' }"
          @click="route = 'wallet'"
        >
          我的钱包
        </button>
      </nav>
      <div class="topbar-actions">
        <el-button text @click="route = 'cart'"
          ><el-badge :value="cart.length" :hidden="!cart.length"
            ><el-icon><ShoppingCart /></el-icon></el-badge></el-button
        ><el-dropdown trigger="click" @command="switchRole"
          ><span class="role-switcher"
            ><span class="role-avatar">🤖</span>{{ loggedIn ? roleName : "登录"
            }}<el-icon><ArrowDown /></el-icon></span
          ><template #dropdown
            ><el-dropdown-menu
              ><el-dropdown-item command="shop">商城用户</el-dropdown-item
              ><el-dropdown-item command="admin">管理端</el-dropdown-item
              ><el-dropdown-item divided command="account"
                >个人中心</el-dropdown-item
              ><el-dropdown-item command="logout"
                >退出登录</el-dropdown-item
              ></el-dropdown-menu
            ></template
          ></el-dropdown
        >
      </div>
    </header>
    <main v-if="route === 'guide'" class="page guide-page">
      <section class="hero">
        <img src="/assets/ai-shopping-hero.png" alt="3C AI 导购" />
        <div>
          <p class="eyebrow">🤖 AI SHOPPING GUIDE</p>
          <h1>把需求交给我，帮你选得更合适</h1>
          <p>
            我会结合你的预算、用途、商品库存与价格，为你生成可直接购买的推荐清单。
          </p>
        </div>
        <div class="hero-tags">
          <span>✓ 理解需求</span><span>✓ 实时查价</span><span>✓ 可靠库存</span
          ><span>✓ 推荐解释</span>
        </div>
      </section>
      <section class="guide-grid">
        <article class="input-card">
          <p class="step">STEP 01 <em>AI 在线</em></p>
          <h2>告诉我你想买什么</h2>
          <el-input
            v-model="need"
            type="textarea"
            :rows="6"
            maxlength="500"
            show-word-limit
            placeholder="例如：想买一台适合大学生写代码和做笔记的笔记本，预算 5000 左右，希望轻薄、续航好……"
          />
          <div class="form-row">
            <el-form-item label="预算上限"
              ><el-input-number
                v-model="budget"
                :min="0"
                :step="500" /></el-form-item
            ><el-form-item label="偏好品类"
              ><el-select placeholder="选择品类"
                ><el-option label="笔记本" value="laptop" /><el-option
                  label="手机"
                  value="phone" /></el-select
            ></el-form-item>
          </div>
          <el-button
            class="guide-btn"
            type="primary"
            :loading="loading"
            @click="runGuide"
            ><el-icon><MagicStick /></el-icon> 生成智能推荐</el-button
          >
        </article>
        <article class="result-card">
          <p class="step">STEP 02 <em>已核验</em></p>
          <h2>AI 推荐结果</h2>
          <template v-if="guide">
            <div
              v-for="item in guide.items"
              :key="item.id"
              class="recommendation"
            >
              <img
                class="recommendation-image"
                :src="item.imageUrl || item.cover"
                :alt="item.name"
                loading="lazy"
              />
              <div>
                <el-tag size="small">TOP 推荐</el-tag>
                <h3>{{ item.name }}</h3>
                <p>{{ item.specs }}</p>
                <p class="reason">{{ item.reason }}</p>
                <b>¥{{ item.price }}</b>
              </div>
              <el-button type="primary" size="small" @click="addCart(item)"
                >加入购物车</el-button
              >
            </div>
          </template>
          <div v-else class="empty-result">
            <el-icon :size="54"><ChatDotRound /></el-icon>
            <p>填写你的需求，AI 将为你筛选并核验商品。</p>
          </div>
        </article>
      </section>
      <section v-if="guide?.steps?.length" class="guide-trace-card">
        <header class="guide-trace-header">
          <div>
            <p class="guide-trace-eyebrow">AGENT RUN TRACE</p>
            <h2>Agent 执行轨迹</h2>
          </div>
          <p class="guide-trace-hint">本次推荐的处理流程</p>
        </header>
        <el-steps
          class="guide-trace-steps"
          :active="guide.steps.length"
          finish-status="success"
          align-center
        >
          <el-step
            v-for="s in guide.steps"
            :key="s.name"
            :title="s.name"
            :description="`${s.duration}ms · 工具调用已记录`"
          />
        </el-steps>
      </section>
      <GuideHistory :records="guideHistory" @select="restoreGuide" />
    </main>
    <main v-else-if="route === 'home'" class="page">
      <section class="home-banner">
        <div>
          <h1>好物精选，正品保障</h1>
          <p>全场包邮 · 七天无理由退换 · 余额支付立减</p>
        </div>
        <el-button plain size="large" @click="route = 'guide'"
          >挑花眼了？让 AI 帮我选 →</el-button
        >
      </section>
      <section class="category-strip">
        <button
          :class="{ active: !category }"
          @click="
            category = '';
            searchProducts();
          "
        >
          全部商品</button
        ><button
          v-for="item in categories"
          :key="item"
          :class="{ active: category === item }"
          @click="
            category = item;
            searchProducts();
          "
        >
          {{ item }}
        </button>
      </section>
      <section class="search-strip">
        <el-input
          v-model="keyword"
          placeholder="搜索商品名称、卖点或标签"
          @keyup.enter="searchProducts"
          ><template #prefix
            ><el-icon><Search /></el-icon></template></el-input
        ><el-select
          v-model="selectedBrand"
          placeholder="全部品牌"
          @change="searchProducts"
          ><el-option label="全部品牌" value="" /><el-option
            v-for="brand in brands"
            :key="brand"
            :label="brand"
            :value="brand" /></el-select
        ><el-button type="primary" @click="searchProducts">搜索</el-button
        ><span class="results-count">共 {{ products.length }} 件</span>
      </section>
      <div class="product-grid">
        <article
          v-for="p in products"
          :key="p.id"
          class="product-card"
          @click="openProductDetail(p)"
        >
          <div
            class="product-visual"
            :style="{
              backgroundImage: `url('${p.imageUrl || p.cover || 'none'}'), url('/assets/ai-shopping-hero.png')`,
            }"
          >
            <el-tag>{{ p.tag }}</el-tag>
          </div>
          <p class="brand">{{ p.brand }} · {{ p.category }}</p>
          <h3>{{ p.name }}</h3>
          <p>{{ p.specs }}</p>
          <div class="product-meta">
            <strong>¥{{ p.price.toLocaleString() }}</strong
            ><span class="rating">★ {{ p.rating }}</span>
          </div>
          <small class="source-note"
            >{{ p.sourcePlatform }}参考 · 库存 {{ p.stock }}</small
          ><el-button type="primary" @click.stop="addCart(p)"
            >加入购物车</el-button
          >
        </article>
      </div>
    </main>
    <ProductDetailPage
      v-else-if="route === 'product-detail' && detail"
      :product="detail"
      v-model:question="question"
      :answer="answer"
      :is-favorite="isFavorite(detail)"
      @ask="ask"
      @add-cart="addCart"
      @toggle-favorite="toggleFavorite"
      @back="closeProductDetail"
    />
    <CartPage
      v-else-if="route === 'cart'"
      :items="cart"
      @continue="route = 'home'"
      @remove="removeCartItem"
      @remove-selected="removeSelectedCartItems"
      @qty-change="updateCartQty"
      @checkout="checkoutSelected"
      @open="openProductDetail"
    />
    <AccountPage v-else-if="route === 'account'" />
    <OrdersPage
      v-else-if="route === 'orders'"
      :orders="orders"
      @continue="route = 'home'"
      @review="submitOrderReview"
    />
    <FavoritesPage
      v-else-if="route === 'favorites'"
      :products="allProducts"
      :favorite-ids="favorites"
      @continue="route = 'home'"
      @add-cart="addCart"
      @remove="removeFavorite"
      @open="openProductDetail"
    />
    <WalletPage v-else-if="route === 'wallet'" @recharge="walletRecharged" />
  </template>
</template>
