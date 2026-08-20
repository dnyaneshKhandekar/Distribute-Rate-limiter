-- ============================================================
-- token_bucket.lua
--
-- Atomic token-bucket rate limiter, executed entirely inside
-- Redis via EVAL/EVALSHA. Because Redis runs Lua scripts as a
-- single atomic operation, this avoids the read-then-write race
-- condition that happens when the same logic is split across
-- multiple round-trips from the application (GET tokens, GET
-- lastRefillTime, compute, SET tokens) — which is unsafe when
-- multiple app instances hit the same key concurrently.
--
-- KEYS[1] = bucket key, e.g. "rate_limit:<clientId>"
-- ARGV[1] = capacity      -> max tokens the bucket can hold
-- ARGV[2] = refillRate    -> tokens added per elapsed second
-- ARGV[3] = now           -> current time in epoch milliseconds
--
-- Returns: { allowed (0/1), remainingTokens, retryAfterMillis }
-- ============================================================

local key = KEYS[1]

local capacity = tonumber(ARGV[1])
local refillRate = tonumber(ARGV[2])

-- Get current time from Redis itself.
local redisTime = redis.call("TIME")

local now =
(tonumber(redisTime[1]) * 1000)
        + math.floor(tonumber(redisTime[2]) / 1000)

-- Read bucket state.
local bucket = redis.call(
        "HMGET",
        key,
        "tokens",
        "lastRefillTime"
)

local tokens = tonumber(bucket[1])
local lastRefillTime = tonumber(bucket[2])

-- First request for this client.
if tokens == nil or lastRefillTime == nil then
    tokens = capacity
    lastRefillTime = now
end

-- Calculate elapsed time.
local elapsedMillis = now - lastRefillTime

if elapsedMillis < 0 then
    elapsedMillis = 0
end

-- Refill only for complete refill intervals.
local elapsedSeconds = math.floor(elapsedMillis / 1000)

if elapsedSeconds > 0 then

    local tokensToAdd = elapsedSeconds * refillRate

    tokens = math.min(
            capacity,
            tokens + tokensToAdd
    )

    -- Preserve leftover milliseconds.
    lastRefillTime =
    lastRefillTime + (elapsedSeconds * 1000)
end

local allowed = 0
local retryAfterMillis = 0

if tokens >= 1 then

    tokens = tokens - 1
    allowed = 1

else

    -- Time until the next refill interval.
    local millisPerToken = 1000 / refillRate

    local elapsedSinceRefill =
    now - lastRefillTime

    retryAfterMillis =
    math.ceil(
            millisPerToken -
                    (elapsedSinceRefill % millisPerToken)
    )
end

-- Save bucket state.
redis.call(
        "HSET",
        key,
        "tokens",
        tokens,
        "lastRefillTime",
        lastRefillTime
)

-- Remove inactive buckets after 1 hour.
redis.call(
        "PEXPIRE",
        key,
        3600000
)

return {
    allowed,
    math.floor(tokens),
    retryAfterMillis
}