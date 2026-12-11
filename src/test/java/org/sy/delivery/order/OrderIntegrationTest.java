package org.sy.delivery.order;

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
import org.sy.delivery.order.domain.OrderItemRepository;
import org.sy.delivery.order.domain.OrderRepository;
import org.sy.delivery.store.domain.StoreRepository;
import org.sy.delivery.support.IntegrationTestSupport;
import org.sy.delivery.user.domain.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 주문 생성·조회 API를 실제 MySQL 위에서 확인한다.
 * 가게 기본값: 최소 주문 15,000원, 배달비 3,000원
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrderIntegrationTest extends IntegrationTestSupport {

    static final String DONG = "1174010900";
    static final String OTHER_DONG = "1174010100";
    static final String ADDRESS = "서울 강동구 강일동 1번지 101호";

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

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    OrderItemRepository orderItemRepository;

    @AfterEach
    void cleanUp() {
        orderItemRepository.deleteAllInBatch();
        orderRepository.deleteAllInBatch();
        cartItemRepository.deleteAllInBatch();
        menuRepository.deleteAllInBatch();
        storeRepository.deleteAll();
        userRepository.deleteAllInBatch();
    }

    // ---- 주문 생성 ----

    @Test
    @DisplayName("주문하면 201이고, 결제 대기 상태로 금액이 계산되며 장바구니가 비워진다")
    void createOrder() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = openStore(owner, "강일 치킨", DONG);
        String fried = registerMenu(owner, storeId, "후라이드", 18000, 10);
        String coke = registerMenu(owner, storeId, "콜라", 2000, 10);
        addItem(customer, fried, 2);
        addItem(customer, coke, 1);

        order(customer, ADDRESS, DONG)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.storeId").value(storeId))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.totalAmount").value(18000 * 2 + 2000))
                .andExpect(jsonPath("$.deliveryFee").value(3000))
                .andExpect(jsonPath("$.paymentAmount").value(18000 * 2 + 2000 + 3000))
                .andExpect(jsonPath("$.address").value(ADDRESS))
                .andExpect(jsonPath("$.orderedAt").value(notNullValue()));

        getCart(customer).andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    @DisplayName("주문 항목에는 메뉴 이름·가격이 복사되어, 나중에 메뉴 가격이 바뀌어도 그대로다")
    void orderKeepsPriceSnapshot() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = openStore(owner, "강일 치킨", DONG);
        String fried = registerMenu(owner, storeId, "후라이드", 18000, 10);
        addItem(customer, fried, 1);
        String orderId = createOrderAndGetId(customer);

        patchJson(owner, "/api/v1/owner/stores/" + storeId + "/menus/" + fried, """
                {"name":"후라이드 리뉴얼","price":25000,"stock":10}
                """).andExpect(status().isOk());

        getOrder(customer, orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].menuId").value(fried))
                .andExpect(jsonPath("$.items[0].menuName").value("후라이드"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(18000))
                .andExpect(jsonPath("$.items[0].quantity").value(1))
                .andExpect(jsonPath("$.items[0].lineTotal").value(18000))
                .andExpect(jsonPath("$.totalAmount").value(18000));
    }

    @Test
    @DisplayName("장바구니가 비어 있으면 400 CART_EMPTY")
    void cannotOrderEmptyCart() throws Exception {
        String customer = loginAs("customer@delivery.com", "CUSTOMER");

        order(customer, ADDRESS, DONG)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CART_EMPTY"));
    }

    @Test
    @DisplayName("가게가 영업 중이 아니면 409 STORE_CLOSED이고, 장바구니는 그대로다")
    void cannotOrderFromClosedStore() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = openStore(owner, "강일 치킨", DONG);
        String fried = registerMenu(owner, storeId, "후라이드", 18000, 10);
        addItem(customer, fried, 1);
        changeStoreStatus(owner, storeId, "CLOSED");

        order(customer, ADDRESS, DONG)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STORE_CLOSED"));

        getCart(customer).andExpect(jsonPath("$.items", hasSize(1)));
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    @DisplayName("가게가 배달하지 않는 동이면 409 DELIVERY_AREA_NOT_SUPPORTED")
    void cannotOrderOutsideDeliveryArea() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = openStore(owner, "강일 치킨", DONG);
        String fried = registerMenu(owner, storeId, "후라이드", 18000, 10);
        addItem(customer, fried, 1);

        order(customer, ADDRESS, OTHER_DONG)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DELIVERY_AREA_NOT_SUPPORTED"));

        assertThat(orderRepository.count()).isZero();
    }

    @Test
    @DisplayName("담은 뒤 메뉴가 품절되면 409 MENU_SOLD_OUT이고, 주문은 저장되지 않는다")
    void cannotOrderSoldOutMenu() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = openStore(owner, "강일 치킨", DONG);
        String fried = registerMenu(owner, storeId, "후라이드", 18000, 10);
        String spicy = registerMenu(owner, storeId, "양념", 19000, 10);
        addItem(customer, fried, 1);
        addItem(customer, spicy, 1);

        patchJson(owner, "/api/v1/owner/stores/" + storeId + "/menus/" + spicy + "/status", """
                {"status":"SOLD_OUT"}
                """).andExpect(status().isOk());

        order(customer, ADDRESS, DONG)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MENU_SOLD_OUT"));

        assertThat(orderRepository.count()).isZero();
        assertThat(orderItemRepository.count()).isZero();
        getCart(customer).andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    @DisplayName("합계가 최소 주문 금액보다 적으면 409 BELOW_MIN_ORDER_AMOUNT")
    void cannotOrderBelowMinAmount() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = openStore(owner, "강일 치킨", DONG);
        String coke = registerMenu(owner, storeId, "콜라", 2000, 10);
        addItem(customer, coke, 3);

        order(customer, ADDRESS, DONG)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BELOW_MIN_ORDER_AMOUNT"));

        getCart(customer).andExpect(jsonPath("$.items", hasSize(1)));
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    @DisplayName("합계가 최소 주문 금액과 같으면 주문할 수 있다 (경계값)")
    void canOrderAtExactlyMinAmount() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = openStore(owner, "강일 치킨", DONG);
        String set = registerMenu(owner, storeId, "세트", 15000, 10);
        addItem(customer, set, 1);

        order(customer, ADDRESS, DONG)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(15000));
    }

    @Test
    @DisplayName("주소가 비었거나 동 코드가 10자리 숫자가 아니면 400")
    void invalidRequest() throws Exception {
        String customer = loginAs("customer@delivery.com", "CUSTOMER");

        order(customer, "", DONG).andExpect(status().isBadRequest());
        order(customer, ADDRESS, "12345").andExpect(status().isBadRequest());
        order(customer, ADDRESS, "abcdefghij").andExpect(status().isBadRequest());
        postJson(customer, "/api/v1/orders", "{}").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("주문은 로그인해야 한다 (401)")
    void orderNeedsLogin() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"address":"%s","dongCode":"%s"}
                                """.formatted(ADDRESS, DONG)))
                .andExpect(status().isUnauthorized());
    }

    // ---- 주문 조회 ----

    @Test
    @DisplayName("내 주문은 조회할 수 있다")
    void getMyOrder() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = openStore(owner, "강일 치킨", DONG);
        String fried = registerMenu(owner, storeId, "후라이드", 18000, 10);
        addItem(customer, fried, 2);
        String orderId = createOrderAndGetId(customer);

        getOrder(customer, orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.paymentAmount").value(18000 * 2 + 3000));
    }

    @Test
    @DisplayName("남의 주문은 없는 주문처럼 404다 (존재 여부를 숨긴다)")
    void cannotGetOthersOrder() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customerA = loginAs("a@delivery.com", "CUSTOMER");
        String customerB = loginAs("b@delivery.com", "CUSTOMER");
        String storeId = openStore(owner, "강일 치킨", DONG);
        String fried = registerMenu(owner, storeId, "후라이드", 18000, 10);
        addItem(customerA, fried, 1);
        String orderIdOfA = createOrderAndGetId(customerA);

        getOrder(customerB, orderIdOfA)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    @DisplayName("없는 주문은 404")
    void unknownOrder() throws Exception {
        String customer = loginAs("customer@delivery.com", "CUSTOMER");

        getOrder(customer, "999999999")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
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

    // 가게를 등록하고, 배달 지역을 정한 뒤 영업을 시작한다
    private String openStore(String ownerToken, String name, String dongCode) throws Exception {
        String body = postJson(ownerToken, "/api/v1/owner/stores", """
                {"name":"%s","category":"CHICKEN","minOrderAmount":15000,"deliveryFee":3000}
                """.formatted(name))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String storeId = JsonPath.read(body, "$.id");

        mockMvc.perform(put("/api/v1/owner/stores/" + storeId + "/delivery-areas")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dongCodes":["%s"]}
                                """.formatted(dongCode)))
                .andExpect(status().isOk());

        changeStoreStatus(ownerToken, storeId, "OPEN");
        return storeId;
    }

    private void changeStoreStatus(String ownerToken, String storeId, String status) throws Exception {
        patchJson(ownerToken, "/api/v1/owner/stores/" + storeId + "/status", """
                {"status":"%s"}
                """.formatted(status))
                .andExpect(status().isOk());
    }

    private String registerMenu(String ownerToken, String storeId, String name, int price, int stock) throws Exception {
        String body = postJson(ownerToken, "/api/v1/owner/stores/" + storeId + "/menus", """
                {"name":"%s","price":%d,"stock":%d}
                """.formatted(name, price, stock))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private void addItem(String token, String menuId, int quantity) throws Exception {
        postJson(token, "/api/v1/cart/items", """
                {"menuId":"%s","quantity":%d}
                """.formatted(menuId, quantity))
                .andExpect(status().isOk());
    }

    private ResultActions order(String token, String address, String dongCode) throws Exception {
        return postJson(token, "/api/v1/orders", """
                {"address":"%s","dongCode":"%s"}
                """.formatted(address, dongCode));
    }

    private String createOrderAndGetId(String token) throws Exception {
        String body = order(token, ADDRESS, DONG)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions getOrder(String token, String orderId) throws Exception {
        return mockMvc.perform(get("/api/v1/orders/" + orderId)
                .header("Authorization", "Bearer " + token));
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
}
