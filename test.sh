#!/usr/bin/env bash
# End-to-end check. Usage: bash test.sh http://localhost:8080   (needs a fresh database)
B=${1:-http://localhost:8080}
fail=0
check() { if [ "$2" = "$3" ]; then r=ok; else r=FAIL; fail=1; fi; printf '%-44s %-6s (want %s) %s\n' "$1" "$2" "$3" "$r"; }
code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
json=(-H 'Content-Type: application/json')
pw='test-password-123'

register() { curl -s "${json[@]}" -d "{\"username\":\"$1\",\"password\":\"$pw\",\"displayName\":\"$1\"}" "$B/api/auth/register" | sed -E 's/.*"token":"([^"]+)".*/\1/'; }

check "matches need a token" "$(code $B/api/matches)" 401
check "forged token rejected" "$(code -H 'Authorization: Bearer a.b.c' $B/api/matches)" 401
A=$(register alice); C=$(register carol)
a=(-H "Authorization: Bearer $A"); c=(-H "Authorization: Bearer $C")
sleep 2
check "duplicate username" "$(code "${json[@]}" -d "{\"username\":\"alice\",\"password\":\"$pw\",\"displayName\":\"x\"}" $B/api/auth/register)" 409
check "short password" "$(code "${json[@]}" -d '{"username":"bobby","password":"short","displayName":"x"}' $B/api/auth/register)" 400
check "wrong password" "$(code "${json[@]}" -d '{"username":"alice","password":"nope-nope-nope"}' $B/api/auth/login)" 401
check "right password" "$(code "${json[@]}" -d "{\"username\":\"alice\",\"password\":\"$pw\"}" $B/api/auth/login)" 200

people=$(curl -s "${a[@]}" $B/api/users)
# the first sample profile likes every newcomer, the second does not
liker=$(echo "$people" | grep -oE '"id":[0-9]+,"displayName":"Asha"' | grep -oE '[0-9]+')
other=$(echo "$people" | grep -oE '"id":[0-9]+,"displayName":"Kabir"' | grep -oE '[0-9]+')
check "swipe accepted" "$(code "${a[@]}" "${json[@]}" -d "{\"toId\":$liker,\"like\":true}" $B/api/swipes)" 202
check "same swipe twice" "$(code "${a[@]}" "${json[@]}" -d "{\"toId\":$liker,\"like\":true}" $B/api/swipes)" 409
check "like without a like back" "$(code "${a[@]}" "${json[@]}" -d "{\"toId\":$other,\"like\":true}" $B/api/swipes)" 202
sleep 3
check "alice has exactly one match" "$(curl -s "${a[@]}" $B/api/matches | grep -o userId | wc -l | tr -d ' ')" 1
check "alice has exactly one notification" "$(curl -s "${a[@]}" $B/api/notifications | grep -o otherId | wc -l | tr -d ' ')" 1
check "carol sees none of alice's matches" "$(curl -s "${c[@]}" $B/api/matches)" '[]'
me=$(curl -s "${a[@]}" $B/api/users/me | grep -oE '"id":[0-9]+' | grep -oE '[0-9]+')
check "cannot swipe on yourself" "$(code "${a[@]}" "${json[@]}" -d "{\"toId\":$me,\"like\":true}" $B/api/swipes)" 400
check "no password hash in profile" "$(curl -s "${a[@]}" $B/api/users/me | grep -c -i hash)" 0
exit $fail
