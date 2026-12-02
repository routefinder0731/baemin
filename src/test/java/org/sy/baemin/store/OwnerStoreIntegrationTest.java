package org.sy.baemin.store;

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
import org.sy.baemin.store.domain.StoreRepository;
import org.sy.baemin.support.IntegrationTestSupport;
import org.sy.baemin.user.domain.UserRepository;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

/**
 * 사장님 가게 등록·목록 API를 실제 MySQL 위에서 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OwnerStoreIntegrationTest extends IntegrationTestSupport {

    private static final String STORES_URL = "/api/v1/owner/stores";

    private static final String VALID_STORE = """
            {"name":"교촌치킨 강일점","category":"CHICKEN","minOrderAmount":15000,"deliveryFee":3000}
            """;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository userRepository;

    @Autowired
    StoreRepository storeRepository;

    @AfterEach
    void cleanUp() {
        storeRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("사장님이 가게를 등록하면 201이고, 새 가게는 CLOSED 상태이며 id는 문자열이다")
    void registerSuccess() throws Exception {
        String token = loginAs("owner@baemin.com", "OWNER");

        registerStore(token, VALID_STORE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.name").value("교촌치킨 강일점"))
                .andExpect(jsonPath("$.category").value("CHICKEN"))
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    @DisplayName("등록한 가게는 실제로 저장되어 내 가게 목록에 나온다")
    void registeredStoreAppearsInMyList() throws Exception {
        String token = loginAs("owner@baemin.com", "OWNER");
        registerStore(token, VALID_STORE).andExpect(status().isCreated());

        myStores(token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("교촌치킨 강일점"));
    }

    @Test
    @DisplayName("내 가게 목록에는 다른 사장님의 가게가 나오지 않는다")
    void myListShowsOnlyMyStores() throws Exception {
        String ownerA = loginAs("a@baemin.com", "OWNER");
        String ownerB = loginAs("b@baemin.com", "OWNER");
        registerStore(ownerA, VALID_STORE).andExpect(status().isCreated());
        registerStore(ownerB, """
                {"name":"B피자","category":"PIZZA","minOrderAmount":20000,"deliveryFee":2000}
                """).andExpect(status().isCreated());

        myStores(ownerA)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("교촌치킨 강일점"));
    }

    @Test
    @DisplayName("고객은 가게를 등록할 수 없다 (403)")
    void customerCannotRegister() throws Exception {
        String token = loginAs("customer@baemin.com", "CUSTOMER");

        registerStore(token, VALID_STORE)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("토큰 없이 가게를 등록하면 401이다")
    void noTokenUnauthorized() throws Exception {
        mockMvc.perform(post(STORES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_STORE))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("최소 주문 금액이 빠지면 0원으로 저장되지 않고 400이다")
    void missingAmountIsRejected() throws Exception {
        String token = loginAs("owner@baemin.com", "OWNER");

        registerStore(token, """
                {"name":"교촌치킨 강일점","category":"CHICKEN","deliveryFee":3000}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    @DisplayName("배달비가 음수면 400이다")
    void negativeFeeIsRejected() throws Exception {
        String token = loginAs("owner@baemin.com", "OWNER");

        registerStore(token, """
                {"name":"교촌치킨 강일점","category":"CHICKEN","minOrderAmount":15000,"deliveryFee":-1}
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("없는 카테고리면 400이다")
    void unknownCategoryIsRejected() throws Exception {
        String token = loginAs("owner@baemin.com", "OWNER");

        registerStore(token, """
                {"name":"교촌치킨 강일점","category":"BAR","minOrderAmount":15000,"deliveryFee":3000}
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("본인 가게를 수정하면 200이고, 다시 조회해도 바뀐 값이 나온다")
    void updateOwnStore() throws Exception {
        String token = loginAs("owner@baemin.com", "OWNER");
        String storeId = registerAndGetId(token);

        patchJson(token, STORES_URL + "/" + storeId, """
            {"name":"교촌치킨 강동점","minOrderAmount":18000,"deliveryFee":0}
            """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("교촌치킨 강동점"));

        myStores(token)
                .andExpect(jsonPath("$[0].name").value("교촌치킨 강동점"))
                .andExpect(jsonPath("$[0].minOrderAmount").value(18000))
                .andExpect(jsonPath("$[0].deliveryFee").value(0));
    }

    @Test
    @DisplayName("다른 사장님의 가게는 수정할 수 없고(403), 원래 값이 그대로다")
    void cannotUpdateOthersStore() throws Exception {
        String ownerA = loginAs("a@baemin.com", "OWNER");
        String ownerB = loginAs("b@baemin.com", "OWNER");
        String storeIdOfA = registerAndGetId(ownerA);

        patchJson(ownerB, STORES_URL + "/" + storeIdOfA, """
            {"name":"뺏은 가게","minOrderAmount":1,"deliveryFee":1}
            """)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        myStores(ownerA).andExpect(jsonPath("$[0].name").value("교촌치킨 강일점"));
    }

    @Test
    @DisplayName("없는 가게를 수정하면 404 STORE_NOT_FOUND다")
    void updateUnknownStore() throws Exception {
        String token = loginAs("owner@baemin.com", "OWNER");

        patchJson(token, STORES_URL + "/999999999", """
            {"name":"없는 가게","minOrderAmount":0,"deliveryFee":0}
            """)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STORE_NOT_FOUND"));
    }

    @Test
    @DisplayName("영업 상태를 OPEN으로 바꾸면 저장되고, 다시 CLOSED로 바꿀 수 있다")
    void changeStatus() throws Exception {
        String token = loginAs("owner@baemin.com", "OWNER");
        String storeId = registerAndGetId(token);
        String statusUrl = STORES_URL + "/" + storeId + "/status";

        patchJson(token, statusUrl, """
            {"status":"OPEN"}
            """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));
        myStores(token).andExpect(jsonPath("$[0].status").value("OPEN"));

        patchJson(token, statusUrl, """
            {"status":"CLOSED"}
            """)
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    @DisplayName("상태 값이 빠지면 가게가 닫히지 않고 400이다")
    void missingStatusIsRejected() throws Exception {
        String token = loginAs("owner@baemin.com", "OWNER");
        String storeId = registerAndGetId(token);

        patchJson(token, STORES_URL + "/" + storeId + "/status", "{}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("다른 사장님의 가게 영업 상태는 바꿀 수 없다 (403)")
    void cannotChangeOthersStatus() throws Exception {
        String ownerA = loginAs("a@baemin.com", "OWNER");
        String ownerB = loginAs("b@baemin.com", "OWNER");
        String storeIdOfA = registerAndGetId(ownerA);

        patchJson(ownerB, STORES_URL + "/" + storeIdOfA + "/status", """
            {"status":"OPEN"}
            """)
                .andExpect(status().isForbidden());

        myStores(ownerA).andExpect(jsonPath("$[0].status").value("CLOSED"));
    }

    @Test
    @DisplayName("고객은 가게를 수정할 수 없다 (403)")
    void customerCannotUpdate() throws Exception {
        String owner = loginAs("owner@baemin.com", "OWNER");
        String customer = loginAs("customer@baemin.com", "CUSTOMER");
        String storeId = registerAndGetId(owner);

        patchJson(customer, STORES_URL + "/" + storeId, """
            {"name":"고객이 바꾼 이름","minOrderAmount":0,"deliveryFee":0}
            """)
                .andExpect(status().isForbidden());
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

    private ResultActions registerStore(String token, String body) throws Exception {
        return mockMvc.perform(post(STORES_URL)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions myStores(String token) throws Exception {
        return mockMvc.perform(get(STORES_URL)
                .header("Authorization", "Bearer " + token));
    }

    private String registerAndGetId(String token) throws Exception {
        String body = registerStore(token, VALID_STORE)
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


}