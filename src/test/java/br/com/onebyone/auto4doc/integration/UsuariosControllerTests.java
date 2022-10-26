package br.com.onebyone.auto4doc.integration;

import br.com.onebyone.auto4doc.db.model.Login;
import br.com.onebyone.auto4doc.db.model.ResponseDTO;
import org.assertj.core.api.BDDAssertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.util.LinkedHashMap;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class UsuariosControllerTests {

    @Value("${local.server.port}")
    private int port;

    private static final String PREFIX_URL = "http://localhost:";
    private static final String BASE_URL = "/auto4doc/api";
    private static final String CONTEXT = "/usuarios";

    private final TestRestTemplate testRestTemplate;

    @Autowired
    public UsuariosControllerTests(TestRestTemplate testRestTemplate) {
        this.testRestTemplate = testRestTemplate;
    }

    private String authenticateUser() {
        String url = PREFIX_URL + this.port + BASE_URL + "/auth/token";
        Login login = new Login();
        login.setEmail("jsoares@1by1.com.br");
        login.setSenha("jsoares");
        ResponseEntity<ResponseDTO> entity = this.testRestTemplate.postForEntity(url, login, ResponseDTO.class);
        if (entity.getStatusCode().is2xxSuccessful()) {
            LinkedHashMap map = (LinkedHashMap) entity.getBody().getContent();
            return map.get("accessToken").toString();
        }
        return null;
    }

    private String buildURL(String suffix) {
        return PREFIX_URL + this.port + BASE_URL + CONTEXT + suffix;
    }

    @Test
    public void shouldReturn200WhenSendingRequestToController() throws Exception {
        String jwt = authenticateUser();
        if (jwt != null) {
            HttpHeaders headers = new HttpHeaders();
            headers.add("Authorization", "Bearer " + jwt);

            @SuppressWarnings("rawtypes")
            ResponseEntity<ResponseDTO> entity = this.testRestTemplate
                    .exchange(buildURL(""), HttpMethod.GET, new HttpEntity<>(headers), ResponseDTO.class);

            BDDAssertions.then(entity.getStatusCode()).isEqualTo(HttpStatus.OK);
        } else {
            BDDAssertions.fail("Authentication failure");
        }
    }

}