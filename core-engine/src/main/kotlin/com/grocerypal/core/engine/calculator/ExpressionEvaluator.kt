package com.grocerypal.core.engine.calculator

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.ArrayDeque

/**
 * Deterministic mathematical expression parser and evaluator for in-app keypad calculator.
 *
 * Capabilities:
 * - Supports operators: +, -, *, ×, /, ÷
 * - Supports parentheses and decimal numbers
 * - Standard operator precedence (multiplication and division before addition and subtraction)
 * - Pure [BigDecimal] arithmetic with intermediate scale of 6 and [RoundingMode.HALF_UP]
 * - Gracefully detects division by zero and syntax errors without crashing
 */
object ExpressionEvaluator {

    private const val EVAL_SCALE = 6
    private val ROUNDING = RoundingMode.HALF_UP

    fun evaluate(expression: String): Result<BigDecimal> {
        val sanitized = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace(" ", "")
            .trim()

        if (sanitized.isEmpty()) {
            return Result.failure(IllegalArgumentException("Expression is empty"))
        }

        return try {
            val tokens = tokenize(sanitized)
            val rpn = toRpn(tokens)
            val result = evaluateRpn(rpn)
            Result.success(result.setScale(2, ROUNDING))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun tokenize(expr: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isDigit() || c == '.' -> {
                    val sb = StringBuilder()
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                        sb.append(expr[i])
                        i++
                    }
                    tokens.add(sb.toString())
                    continue
                }
                c == '+' || c == '*' || c == '/' || c == '(' || c == ')' -> {
                    tokens.add(c.toString())
                }
                c == '-' -> {
                    // Check if unary minus (at start of expression or immediately after an operator or '(')
                    val isUnary = tokens.isEmpty() || tokens.last() in listOf("+", "-", "*", "/", "(")
                    if (isUnary) {
                        val sb = StringBuilder("-")
                        i++
                        while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                            sb.append(expr[i])
                            i++
                        }
                        if (sb.length == 1) {
                            throw IllegalArgumentException("Invalid negative operator syntax")
                        }
                        tokens.add(sb.toString())
                        continue
                    } else {
                        tokens.add("-")
                    }
                }
                else -> throw IllegalArgumentException("Unexpected character in expression: $c")
            }
            i++
        }
        return tokens
    }

    private fun precedence(op: String): Int {
        return when (op) {
            "+", "-" -> 1
            "*", "/" -> 2
            else -> 0
        }
    }

    private fun toRpn(tokens: List<String>): List<String> {
        val output = mutableListOf<String>()
        val stack = ArrayDeque<String>()

        for (token in tokens) {
            when {
                token.toDoubleOrNull() != null -> output.add(token)
                token == "(" -> stack.push(token)
                token == ")" -> {
                    while (stack.isNotEmpty() && stack.peek() != "(") {
                        output.add(stack.pop())
                    }
                    if (stack.isEmpty() || stack.pop() != "(") {
                        throw IllegalArgumentException("Mismatched parentheses")
                    }
                }
                token in listOf("+", "-", "*", "/") -> {
                    while (stack.isNotEmpty() && stack.peek() != "(" && precedence(stack.peek()!!) >= precedence(token)) {
                        output.add(stack.pop())
                    }
                    stack.push(token)
                }
                else -> throw IllegalArgumentException("Invalid token: $token")
            }
        }

        while (stack.isNotEmpty()) {
            val top = stack.pop()
            if (top == "(" || top == ")") {
                throw IllegalArgumentException("Mismatched parentheses")
            }
            output.add(top)
        }

        return output
    }

    private fun evaluateRpn(rpn: List<String>): BigDecimal {
        val stack = ArrayDeque<BigDecimal>()

        for (token in rpn) {
            val num = token.toDoubleOrNull()
            if (num != null) {
                stack.push(BigDecimal(token))
            } else {
                if (stack.size < 2) {
                    throw IllegalArgumentException("Invalid expression syntax")
                }
                val b = stack.pop()
                val a = stack.pop()
                val res = when (token) {
                    "+" -> a.add(b)
                    "-" -> a.subtract(b)
                    "*" -> a.multiply(b)
                    "/" -> {
                        if (b.compareTo(BigDecimal.ZERO) == 0) {
                            throw ArithmeticException("Division by zero")
                        }
                        a.divide(b, EVAL_SCALE, ROUNDING)
                    }
                    else -> throw IllegalArgumentException("Unknown operator: $token")
                }
                stack.push(res)
            }
        }

        if (stack.size != 1) {
            throw IllegalArgumentException("Malformed expression")
        }
        return stack.pop()
    }
}
