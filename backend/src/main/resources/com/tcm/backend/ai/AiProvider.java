package com.tcm.backend.ai;

/**
 * Lop truu tuong cho nha cung cap AI (NFR06).
 * Them nha cung cap moi: tao 1 class implements AiProvider trong ai/provider,
 * danh dau @ConditionalOnProperty(name = "tcm.ai.provider", havingValue = "<ten>").
 */
public interface AiProvider {

    String name();

    String model();

    /** Gui prompt, tra ve text tho cua mo hinh. Nem AiException khi loi mang / loi API. */
    String complete(String prompt);
}
