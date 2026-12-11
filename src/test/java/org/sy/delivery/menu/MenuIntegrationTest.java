package org.sy.delivery.menu;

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
import org.sy.delivery.menu.domain.MenuRepository;
import org.sy.delivery.store.domain.StoreRepository;
import org.sy.delivery.support.IntegrationTestSupport;
import org.sy.delivery.user.domain.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 사장님 메뉴 관리와 고객 메뉴 목록 API를 실제 MySQL 위에서 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MenuIntegrationTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository userRepository;

    @Autowired
    StoreRepository storeRepository;

    @Autowired
    MenuRepository menuRepository;

    @AfterEach
    void cleanUp() {
        menuRepository.deleteAllInBatch();
        storeRepository.deleteAll();
        userRepository.deleteAllInBatch();
    }

    // ---- 등록 ----

    @Test
    @DisplayName("사장님이 본인 가게에 메뉴를 등록하면 201이고, 판매 중으로 시작한다")
    void registerMenu() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String storeId = createStore(owner);

        registerMenu(owner, storeId, menuBody("후라이드", 18000, 10))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.storeId").value(storeId))
                .andExpect(jsonPath("$.status").value("ON_SALE"));
    }

    @Test
    @DisplayName("같은 가게에 메뉴를 여러 개 등록할 수 있고, id가 서로 다르다")
    void registerManyMenus() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String storeId = createStore(owner);

        String first = registerMenuAndGetId(owner, storeId, "후라이드", 18000, 10);
        String second = registerMenuAndGetId(owner, storeId, "양념", 19000, 10);

        assertThat(first).isNotEqualTo(second);
        getMenus(owner, storeId).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("재고 0으로 등록하면 품절로 시작한다")
    void registerWithZeroStock() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String storeId = createStore(owner);

        registerMenu(owner, storeId, menuBody("한정 메뉴", 20000, 0))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SOLD_OUT"));
    }

    @Test
    @DisplayName("재고가 빠지면 0개로 등록되지 않고 400이다")
    void missingStockIsRejected() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String storeId = createStore(owner);

        registerMenu(owner, storeId, """
                {"name":"후라이드","price":18000}
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("다른 사장님의 가게에는 메뉴를 등록할 수 없다 (403)")
    void cannotRegisterToOthersStore() throws Exception {
        String ownerA = loginAs("a@delivery.com", "OWNER");
        String ownerB = loginAs("b@delivery.com", "OWNER");
        String storeIdOfA = createStore(ownerA);

        registerMenu(ownerB, storeIdOfA, menuBody("후라이드", 18000, 10))
                .andExpect(status().isForbidden());

        getMenus(ownerA, storeIdOfA).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("고객은 메뉴를 등록할 수 없다 (403)")
    void customerCannotRegister() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner);

        registerMenu(customer, storeId, menuBody("후라이드", 18000, 10))
                .andExpect(status().isForbidden());
    }

    // ---- 수정 ----

    @Test
    @DisplayName("본인 가게 메뉴를 수정하면 200이고, 다시 조회해도 바뀐 값이 나온다")
    void updateMenu() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String storeId = createStore(owner);
        String menuId = registerMenuAndGetId(owner, storeId, "후라이드", 18000, 10);

        patchJson(owner, menuUrl(storeId, menuId), menuBody("크리스피", 19000, 5))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("크리스피"));

        getMenus(owner, storeId)
                .andExpect(jsonPath("$[0].name").value("크리스피"))
                .andExpect(jsonPath("$[0].price").value(19000))
                .andExpect(jsonPath("$[0].stock").value(5));
    }

    @Test
    @DisplayName("수정으로 재고가 0이 되면 자동으로 품절된다")
    void updateToZeroStockMakesSoldOut() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String storeId = createStore(owner);
        String menuId = registerMenuAndGetId(owner, storeId, "후라이드", 18000, 10);

        patchJson(owner, menuUrl(storeId, menuId), menuBody("후라이드", 18000, 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SOLD_OUT"));
    }

    @Test
    @DisplayName("다른 사장님은 가게 경로를 그대로 써도 메뉴를 수정할 수 없고(403), 원래 값이 그대로다")
    void cannotUpdateOthersMenu() throws Exception {
        String ownerA = loginAs("a@delivery.com", "OWNER");
        String ownerB = loginAs("b@delivery.com", "OWNER");
        String storeIdOfA = createStore(ownerA);
        String menuIdOfA = registerMenuAndGetId(ownerA, storeIdOfA, "후라이드", 18000, 10);

        patchJson(ownerB, menuUrl(storeIdOfA, menuIdOfA), menuBody("뺏은 메뉴", 1, 1))
                .andExpect(status().isForbidden());

        getMenus(ownerA, storeIdOfA).andExpect(jsonPath("$[0].name").value("후라이드"));
    }

    @Test
    @DisplayName("내 가게 경로에 다른 가게의 메뉴 id를 넣으면 404 MENU_NOT_FOUND다")
    void menuOfOtherStoreInMyPath() throws Exception {
        String ownerA = loginAs("a@delivery.com", "OWNER");
        String ownerB = loginAs("b@delivery.com", "OWNER");
        String storeIdOfA = createStore(ownerA);
        String storeIdOfB = createStore(ownerB);
        String menuIdOfA = registerMenuAndGetId(ownerA, storeIdOfA, "후라이드", 18000, 10);

        patchJson(ownerB, menuUrl(storeIdOfB, menuIdOfA), menuBody("뺏은 메뉴", 1, 1))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MENU_NOT_FOUND"));

        getMenus(ownerA, storeIdOfA).andExpect(jsonPath("$[0].name").value("후라이드"));
    }

    // ---- 판매 상태 ----

    @Test
    @DisplayName("판매 상태를 품절로 바꿨다가 다시 판매 중으로 바꿀 수 있다")
    void changeStatus() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String storeId = createStore(owner);
        String menuId = registerMenuAndGetId(owner, storeId, "후라이드", 18000, 10);

        patchJson(owner, menuUrl(storeId, menuId) + "/status", """
                {"status":"SOLD_OUT"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SOLD_OUT"));

        patchJson(owner, menuUrl(storeId, menuId) + "/status", """
                {"status":"ON_SALE"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ON_SALE"));
    }

    @Test
    @DisplayName("재고가 0인 메뉴는 판매 중으로 바꿀 수 없다 (409)")
    void cannotSellWithoutStock() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String storeId = createStore(owner);
        String menuId = registerMenuAndGetId(owner, storeId, "한정 메뉴", 20000, 0);

        patchJson(owner, menuUrl(storeId, menuId) + "/status", """
                {"status":"ON_SALE"}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MENU_OUT_OF_STOCK"));

        getMenus(owner, storeId).andExpect(jsonPath("$[0].status").value("SOLD_OUT"));
    }

    // ---- 고객 메뉴 목록 ----

    @Test
    @DisplayName("고객은 가게의 메뉴 목록을 볼 수 있고, 품절 메뉴도 함께 나온다")
    void customerSeesMenus() throws Exception {
        String owner = loginAs("owner@delivery.com", "OWNER");
        String customer = loginAs("customer@delivery.com", "CUSTOMER");
        String storeId = createStore(owner);
        registerMenuAndGetId(owner, storeId, "후라이드", 18000, 10);
        registerMenuAndGetId(owner, storeId, "한정 메뉴", 20000, 0);

        getMenus(customer, storeId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("없는 가게의 메뉴 목록은 빈 목록이 아니라 404 STORE_NOT_FOUND다")
    void menusOfUnknownStore() throws Exception {
        String customer = loginAs("customer@delivery.com", "CUSTOMER");

        getMenus(customer, "999999999")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STORE_NOT_FOUND"));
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

    private String createStore(String ownerToken) throws Exception {
        String body = mockMvc.perform(post("/api/v1/owner/stores")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"교촌치킨 강일점","category":"CHICKEN","minOrderAmount":15000,"deliveryFee":3000}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String menuBody(String name, int price, int stock) {
        return """
                {"name":"%s","price":%d,"stock":%d}
                """.formatted(name, price, stock);
    }

    private String menuUrl(String storeId, String menuId) {
        return "/api/v1/owner/stores/" + storeId + "/menus/" + menuId;
    }

    private ResultActions registerMenu(String token, String storeId, String body) throws Exception {
        return mockMvc.perform(post("/api/v1/owner/stores/" + storeId + "/menus")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String registerMenuAndGetId(String token, String storeId, String name, int price, int stock) throws Exception {
        String body = registerMenu(token, storeId, menuBody(name, price, stock))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions patchJson(String token, String url, String body) throws Exception {
        return mockMvc.perform(patch(url)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions getMenus(String token, String storeId) throws Exception {
        return mockMvc.perform(get("/api/v1/stores/" + storeId + "/menus")
                .header("Authorization", "Bearer " + token));
    }
}