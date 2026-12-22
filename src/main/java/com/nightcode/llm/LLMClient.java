package  com.nightcode.llm;

import com.nightcode.llm.model.LLMRequest;
import com.nightcode.llm.model.LLMResponse;

public interface LLMClient {
       LLMResponse send(LLMRequest request);
}