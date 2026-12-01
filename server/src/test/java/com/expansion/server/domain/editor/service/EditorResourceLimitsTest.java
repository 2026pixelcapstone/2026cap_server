package com.expansion.server.domain.editor.service;

import com.expansion.server.domain.editor.dto.CanvasSaveRequest;
import com.expansion.server.domain.editor.dto.FrameSaveRequest;
import com.expansion.server.domain.editor.dto.LayerSaveRequest;
import com.expansion.server.global.exception.CustomException;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EditorResourceLimitsTest {
    private CanvasSaveRequest request(int... counts) {
        CanvasSaveRequest request = mock(CanvasSaveRequest.class);
        List<FrameSaveRequest> frames = java.util.Arrays.stream(counts).mapToObj(count -> {
            FrameSaveRequest frame = mock(FrameSaveRequest.class);
            when(frame.getLayerSaveRequests()).thenReturn(
                    Collections.nCopies(count, mock(LayerSaveRequest.class)));
            return frame;
        }).toList();
        when(request.getFrameSaveRequests()).thenReturn(frames);
        return request;
    }

    private void validate(CanvasSaveRequest request, List<Long> previous) {
        EditorService.validateResources(32, 32, request, BigInteger.ZERO, previous);
    }

    @Test
    void permitsLegacyLayerCountsAndReorderingButRejectsGrowth() {
        assertDoesNotThrow(() -> validate(request(20, 25), List.of(30L, 20L)));
        assertDoesNotThrow(() -> validate(request(20, 30), List.of(30L, 20L)));
        assertThrows(CustomException.class, () -> validate(request(31), List.of(30L)));
        assertThrows(CustomException.class, () -> validate(request(21, 21), List.of(30L, 20L)));
        assertThrows(CustomException.class, () -> validate(request(21), List.of()));
    }

    @Test
    void permitsLegacyFrameCountButRejectsGrowth() {
        int[] counts = new int[101];
        java.util.Arrays.fill(counts, 1);
        CanvasSaveRequest request = request(counts);
        assertDoesNotThrow(() -> validate(request, Collections.nCopies(101, 1L)));
        assertThrows(CustomException.class, () -> validate(request, Collections.nCopies(100, 1L)));
        assertThrows(CustomException.class, () -> validate(request, List.of()));
    }

    @Test
    void calculatesPixelsBeyondLongRangeExactly() {
        BigInteger pixels = EditorService.pixelUsage(Integer.MAX_VALUE, Integer.MAX_VALUE, 3);
        assertEquals(new BigInteger("13835058042397261827"), pixels);
        assertTrue(pixels.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0);
        assertDoesNotThrow(() -> EditorService.validateResources(Integer.MAX_VALUE, Integer.MAX_VALUE,
                request(3), pixels, List.of(3L)));
        assertThrows(CustomException.class, () -> EditorService.validateResources(Integer.MAX_VALUE,
                Integer.MAX_VALUE, request(4), pixels, List.of(3L)));
    }

    @Test
    void enforcesPixelBoundaryAndRejectsEmptyLayers() {
        assertDoesNotThrow(() -> EditorService.validateResources(4096, 4096,
                request(1), BigInteger.ZERO, List.of()));
        assertThrows(CustomException.class, () -> EditorService.validateResources(4097, 4096,
                request(1), BigInteger.ZERO, List.of()));
        assertThrows(CustomException.class, () -> validate(request(0), List.of(30L)));
    }
}
