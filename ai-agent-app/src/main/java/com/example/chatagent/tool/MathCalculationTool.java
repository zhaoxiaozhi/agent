package com.example.chatagent.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class MathCalculationTool {

    private static final Logger log = LoggerFactory.getLogger(MathCalculationTool.class);

    public enum Operation {
        ADD,
        SUBTRACT
    }

    @Tool("精确计算两个数字的加法或减法。用户询问加减法结果时必须调用此工具，不要自行计算")
    public String calculate(
            @P("第一个数字") BigDecimal left,
            @P("运算类型，只能是 ADD 或 SUBTRACT") Operation operation,
            @P("第二个数字") BigDecimal right) {
        BigDecimal result = switch (operation) {
            case ADD -> left.add(right);
            case SUBTRACT -> left.subtract(right);
        };

        String formattedResult = format(result);
        log.info("[工具调用] tool=calculate, left={}, operation={}, right={}, result={}",
                left, operation, right, formattedResult);
        return formattedResult;
    }

    private String format(BigDecimal value) {
        BigDecimal normalized = value.stripTrailingZeros();
        return normalized.signum() == 0 ? "0" : normalized.toPlainString();
    }
}
