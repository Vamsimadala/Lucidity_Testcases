package com.example.zomatooffer;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
public class CartOfferApiTest {

    @Autowired
    private MockMvc mockMvc;

    // Mock the service that provides user segments
    @MockBean
    private UserSegmentService userSegmentService;

    // Mock the service that provides offers for restaurants and segments
    @MockBean
    private OfferService offerService;

    // Test: Flat amount off applied to segment p1
    @Test
    public void testFlatAmountOfferAppliedToP1Segment() throws Exception {
        when(userSegmentService.getSegment(1)).thenReturn("p1");
        when(offerService.getOffersByRestaurantAndSegment(1, "p1"))
            .thenReturn(Collections.singletonList(new Offer("FLATX", 10)));

        String requestJson = "{\"cart_value\":200,\"user_id\":1,\"restaurant_id\":1}";

        mockMvc.perform(post("/api/v1/cart/apply_offer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cart_value").value(190));
    }

    // Test: Flat percent off applied to segment p2
    @Test
    public void testFlatPercentOfferAppliedToP2Segment() throws Exception {
        when(userSegmentService.getSegment(2)).thenReturn("p2");
        when(offerService.getOffersByRestaurantAndSegment(1, "p2"))
            .thenReturn(Collections.singletonList(new Offer("FLATX%", 10)));

        String requestJson = "{\"cart_value\":200,\"user_id\":2,\"restaurant_id\":1}";

        mockMvc.perform(post("/api/v1/cart/apply_offer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cart_value").value(180));
    }

    // Test: No offer applied when user segment has no offers
    @Test
    public void testNoOfferForUserSegment() throws Exception {
        when(userSegmentService.getSegment(3)).thenReturn("p3");
        when(offerService.getOffersByRestaurantAndSegment(1, "p3"))
            .thenReturn(Collections.emptyList());

        String requestJson = "{\"cart_value\":250,\"user_id\":3,\"restaurant_id\":1}";

        mockMvc.perform(post("/api/v1/cart/apply_offer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cart_value").value(250));
    }

    // Test: Multiple offers for segment, highest discount applied
    @Test
    public void testMultipleOffersApplyHighestDiscount() throws Exception {
        when(userSegmentService.getSegment(1)).thenReturn("p1");
        Offer offer10 = new Offer("FLATX", 10);
        Offer offer15 = new Offer("FLATX", 15);
        when(offerService.getOffersByRestaurantAndSegment(1, "p1"))
            .thenReturn(Arrays.asList(offer10, offer15));

        String requestJson = "{\"cart_value\":130,\"user_id\":1,\"restaurant_id\":1}";

        mockMvc.perform(post("/api/v1/cart/apply_offer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cart_value").value(115));
    }

    // Test: Cart value less than flat amount off - cannot go negative
    @Test
    public void testCartValueLessThanFlatAmountOffer() throws Exception {
        when(userSegmentService.getSegment(1)).thenReturn("p1");
        when(offerService.getOffersByRestaurantAndSegment(1, "p1"))
            .thenReturn(Collections.singletonList(new Offer("FLATX", 10)));

        String requestJson = "{\"cart_value\":4,\"user_id\":1,\"restaurant_id\":1}";

        mockMvc.perform(post("/api/v1/cart/apply_offer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cart_value").value(0));
    }

    // Test: Invalid user_id returns original cart value (no discount)
    @Test
    public void testInvalidUserId() throws Exception {
        when(userSegmentService.getSegment(999)).thenReturn(null);
        when(offerService.getOffersByRestaurantAndSegment(anyInt(), anyString()))
            .thenReturn(Collections.emptyList());

        String requestJson = "{\"cart_value\":200,\"user_id\":999,\"restaurant_id\":1}";

        mockMvc.perform(post("/api/v1/cart/apply_offer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cart_value").value(200));
    }
}
