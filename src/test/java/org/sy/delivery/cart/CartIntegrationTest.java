package org.sy.delivery.cart;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.sy.delivery.cart.domain.CartItemRepository;
import org.sy.delivery.menu.domain.MenuRepository;
import org.sy.delivery.store.domain.StoreRepository;
import org.sy.delivery.support.IntegrationTestSupport;
import org.sy.delivery.user.domain.UserRepository;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 장바구니 API를 실제 MySQL 위에서 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CartIntegrationTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository userRepository;

    @Autowired
    StoreRepository storeRepository;

    @Autowired
    MenuRepository menuRepository;

    @Autowired
    CartItemRepository cartItemRepository;

    @AfterEach
    void cleanUp() {
        cartItemRepository.deleteAllInBatch();
        menuRepository.deleteAllInBatch();
        storeRepository.deleteAll();
        userRepository.deleteAllInBatch();
    }

    // ---- 조회 ----

    @Test
    @DisplayName("빈 장바구니는 가게 없음, 항목 없음, 합계 0이다")
    void emptyCart() throws Exception {
        String customer = loginAs("customer@delivery.com", "CUSTOMER");

        getCart(customer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storeId").value(nullValue()))
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.totalPrice").value(0));
    }

    @Test
    @DisplayName("장바구니 조회는 로그인해야 한다 (401)")
    void cartNeedsLogin() throws Exception {
        mockMvc.perform(get("/api/v1/cart"))
                .andExpect(status().isUnauthorized());
    }

    // ---- 담기 ----

    @Test
    @DisplayName("메뉴를 담으면 장바구니에 들어가고 합계가 계산된다")
    void addItem() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String menuId = registerMenu(owner, storeId, "후라이드", 18000, 10);

        addItem(customer, menuId, 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storeId").value(storeId))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].menuId").value(menuId))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].lineTotal").value(36000))
                .andExpect(jsonPath("$.totalPrice").value(36000));
    }

    @Test
    @DisplayName("같은 가게의 여러 메뉴를 담으면 합계가 모두 더해진다")
    void addManyMenus() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String fried = registerMenu(owner, storeId, "후라이드", 18000, 10);
        String spicy = registerMenu(owner, storeId, "양념", 19000, 10);

        addItem(customer, fried, 1).andExpect(status().isOk());
        addItem(customer, spicy, 2)
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.totalPrice").value(18000 + 19000 * 2));
    }

    @Test
    @DisplayName("같은 메뉴를 또 담으면 줄이 늘지 않고 수량이 더해진다")
    void addSameMenuMergesQuantity() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String menuId = registerMenu(owner, storeId, "후라이드", 18000, 10);

        addItem(customer, menuId, 2).andExpect(status().isOk());
        addItem(customer, menuId, 3)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].quantity").value(5));
    }

    @Test
    @DisplayName("다른 가게의 메뉴는 담을 수 없고(409), 기존 장바구니는 그대로다")
    void cannotMixStores() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String chickenStore = createStore(owner, "강일 치킨");
        String pizzaStore = createStore(owner, "강일 피자");
        String fried = registerMenu(owner, chickenStore, "후라이드", 18000, 10);
        String pizza = registerMenu(owner, pizzaStore, "페퍼로니", 22000, 10);

        addItem(customer, fried, 1).andExpect(status().isOk());
        addItem(customer, pizza, 1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CART_STORE_MISMATCH"));

        getCart(customer)
                .andExpect(jsonPath("$.storeId").value(chickenStore))
                .andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    @DisplayName("품절 메뉴는 담을 수 없다 (409)")
    void cannotAddSoldOutMenu() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String menuId = registerMenu(owner, storeId, "한정 메뉴", 20000, 0);

        addItem(customer, menuId, 1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MENU_SOLD_OUT"));
    }

    @Test
    @DisplayName("없는 메뉴는 담을 수 없다 (404)")
    void cannotAddUnknownMenu() throws Exception {
        String customer = loginAs("customer@delivery.com", "CUSTOMER");

        addItem(customer, "999999999", 1)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MENU_NOT_FOUND"));
    }

    @Test
    @DisplayName("더해서 99개를 넘으면 400이고, 수량은 그대로다")
    void cannotExceedMaxQuantity() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String menuId = registerMenu(owner, storeId, "후라이드", 18000, 10);

        addItem(customer, menuId, 60).andExpect(status().isOk());
        addItem(customer, menuId, 50)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CART_QUANTITY_EXCEEDED"));

        getCart(customer).andExpect(jsonPath("$.items[0].quantity").value(60));
    }

    @Test
    @DisplayName("수량이 0이거나 빠지면 400이다")
    void invalidQuantity() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String menuId = registerMenu(owner, storeId, "후라이드", 18000, 10);

        addItem(customer, menuId, 0).andExpect(status().isBadRequest());
        postJson(customer, "/api/v1/cart/items", """
                {"menuId":"%s"}
                """.formatted(menuId))
                .andExpect(status().isBadRequest());
    }

    // ---- 수량 변경, 빼기, 비우기 ----

    @Test
    @DisplayName("수량을 바꾸면 합계도 바뀐다")
    void changeQuantity() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String menuId = registerMenu(owner, storeId, "후라이드", 18000, 10);
        addItem(customer, menuId, 1).andExpect(status().isOk());

        patchJson(customer, "/api/v1/cart/items/" + menuId, """
                {"quantity":3}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.totalPrice").value(54000));
    }

    @Test
    @DisplayName("메뉴를 빼면 204이고, 다시 빼려 하면 404다")
    void removeItem() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String menuId = registerMenu(owner, storeId, "후라이드", 18000, 10);
        addItem(customer, menuId, 1).andExpect(status().isOk());

        deleteWith(customer, "/api/v1/cart/items/" + menuId)
                .andExpect(status().isNoContent());
        getCart(customer).andExpect(jsonPath("$.items", hasSize(0)));

        deleteWith(customer, "/api/v1/cart/items/" + menuId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CART_ITEM_NOT_FOUND"));
    }

    @Test
    @DisplayName("장바구니를 비우면 204이고, 그다음엔 다른 가게 메뉴를 담을 수 있다")
    void clearThenAddOtherStore() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String chickenStore = createStore(owner, "강일 치킨");
        String pizzaStore = createStore(owner, "강일 피자");
        String fried = registerMenu(owner, chickenStore, "후라이드", 18000, 10);
        String spicy = registerMenu(owner, chickenStore, "양념", 19000, 10);
        String pizza = registerMenu(owner, pizzaStore, "페퍼로니", 22000, 10);
        addItem(customer, fried, 1).andExpect(status().isOk());
        addItem(customer, spicy, 1).andExpect(status().isOk());

        deleteWith(customer, "/api/v1/cart").andExpect(status().isNoContent());
        getCart(customer).andExpect(jsonPath("$.items", hasSize(0)));

        addItem(customer, pizza, 1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storeId").value(pizzaStore));
    }

    // ---- 내 장바구니만 ----

    @Test
    @DisplayName("장바구니는 고객마다 따로이고, 남의 장바구니 항목은 바꿀 수 없다")
    void cartsAreSeparatedByUser() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customerA = loginAs("a@delivery.com", "CUSTOMER");
        String customerB = loginAs("b@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String menuId = registerMenu(owner, storeId, "후라이드", 18000, 10);
        addItem(customerA, menuId, 2).andExpect(status().isOk());

        getCart(customerB).andExpect(jsonPath("$.items", hasSize(0)));

        patchJson(customerB, "/api/v1/cart/items/" + menuId, """
                {"quantity":99}
                """)
                .andExpect(status().isNotFound());
        deleteWith(customerB, "/api/v1/cart/items/" + menuId)
                .andExpect(status().isNotFound());

        getCart(customerA).andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    // ---- 가격·상태는 메뉴의 현재 값 ----

    @Test
    @DisplayName("담은 뒤 메뉴 가격이 바뀌면 장바구니에도 바뀐 가격이 보인다")
    void cartShowsCurrentPrice() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String menuId = registerMenu(owner, storeId, "후라이드", 18000, 10);
        addItem(customer, menuId, 2).andExpect(status().isOk());

        patchJson(owner, "/api/v1/owner/stores/" + storeId + "/menus/" + menuId, """
                {"name":"후라이드","price":20000,"stock":10}
                """).andExpect(status().isOk());

        getCart(customer)
                .andExpect(jsonPath("$.items[0].price").value(20000))
                .andExpect(jsonPath("$.totalPrice").value(40000));
    }

    @Test
    @DisplayName("담은 뒤 메뉴가 품절되면 장바구니에 품절 상태로 보인다")
    void cartShowsSoldOut() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner, "강일 치킨");
        String menuId = registerMenu(owner, storeId, "후라이드", 18000, 10);
        addItem(customer, menuId, 1).andExpect(status().isOk());

        patchJson(owner, "/api/v1/owner/stores/" + storeId + "/menus/" + menuId + "/status", """
                {"status":"SOLD_OUT"}
                """).andExpect(status().isOk());

        getCart(customer).andExpect(jsonPath("$.items[0].status").value("SOLD_OUT"));
    }

    // ---- 도우미 ----

    private String loginAs(String email, String role) throws Exception {
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"pass1234!","name":"테스터","role":"%s"}
                                """.formatted(email, role)))
                .andExpect(status().isCreated());

        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"pass1234!"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(body, "$.accessToken");
    }

    private String createStore(String ownerToken, String name) throws Exception {
        String body = postJson(ownerToken, "/api/v1/owner/stores", """
                {"name":"%s","category":"CHICKEN","minOrderAmount":15000,"deliveryFee":3000}
                """.formatted(name))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String registerMenu(String ownerToken, String storeId, String name, int price, int stock) throws Exception {
        String body = postJson(ownerToken, "/api/v1/owner/stores/" + storeId + "/menus", """
                {"name":"%s","price":%d,"stock":%d}
                """.formatted(name, price, stock))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    // 실제 클라이언트처럼 menuId를 문자열로 보낸다
    private ResultActions addItem(String token, String menuId, int quantity) throws Exception {
        return postJson(token, "/api/v1/cart/items", """
                {"menuId":"%s","quantity":%d}
                """.formatted(menuId, quantity));
    }

    private ResultActions getCart(String token) throws Exception {
        return mockMvc.perform(get("/api/v1/cart")
                .header("Authorization", "Bearer " + token));
    }

    private ResultActions postJson(String token, String url, String body) throws Exception {
        return mockMvc.perform(post(url)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions patchJson(String token, String url, String body) throws Exception {
        return mockMvc.perform(patch(url)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions deleteWith(String token, String url) throws Exception {
        return mockMvc.perform(delete(url)
                .header("Authorization", "Bearer " + token));
    }
}