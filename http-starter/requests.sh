#!/usr/bin/env bash
# Задание 4. Управление доступом: проверка API от лица пользователей с разными полномочиями.
# Перед прогоном рекомендуется использовать чистую БД (Flyway создаст схему и учётную запись admin / admin123).
# Запуск сервиса: mvn spring-boot:run (PostgreSQL 18 на localhost:5432, БД tournament_db).
# Аутентификация: HTTP Basic (-u login:password), сессии не используются (STATELESS).
#
# Ожидаемые ID при чистой БД:
#   users: admin=1, alice=2, bob=3
#   players: alice=1, bob=2
#   tournaments: 1 (Noob Cup), 2 (Pro League), 3 (Cascade Test)

set -u
BASE="${BASE:-http://localhost:8080}"

ALICE="alice:pass123"
BOB="bob:pass123"
ADMIN="admin:admin123"

req() {
  # req METHOD PATH CREDENTIALS [JSON]
  local method="$1" path="$2" creds="$3" body="${4:-}"
  local label="${creds%%:*}"
  local -a args=(-i -s -X "$method" "$BASE$path")
  if [ -n "$creds" ]; then args+=(-u "$creds"); fi
  if [ -n "$body" ]; then args+=(-H "Content-Type: application/json" -d "$body"); fi
  echo ">>> $method $path ${label:+[$label]} $body"
  curl "${args[@]}"
  echo
  echo
}

###############################################################################
# 1. Ошибочные сценарии аутентификации и регистрации (401 / 400 / 409)
###############################################################################

# Без учётных данных: доступ закрыт (401)
req GET /players ""
req GET /tournaments ""
req POST /tournaments "" '{"type":"NOOB","name":"Forbidden","gameId":1,"minExp":0,"minPlayers":1,"duration":7}'

# Неверный пароль (401)
req GET /auth/login "alice:wrong"

# Регистрация доступна без аутентификации (201)
req POST /auth/register "" '{"username":"alice","password":"pass123"}'
req POST /auth/register "" '{"username":"bob","password":"pass123"}'

# Повторная регистрация с тем же username (409: уникальный идентификатор)
req POST /auth/register "" '{"username":"alice","password":"other"}'

# Некорректные данные регистрации (400)
req POST /auth/register "" '{"username":"","password":"pass123"}'
req POST /auth/register "" '{"username":"shorty","password":"a"}'

# Проверка входа под своими учётными записями (200)
req GET /auth/login "$ALICE"
req GET /auth/login "$BOB"
req GET /auth/login "$ADMIN"

###############################################################################
# 2. Профили игроков принадлежат пользователям (владельцы: alice=1, bob=2)
###############################################################################

# Каждый пользователь создаёт ровно один профиль игрока (201)
req POST /players "$ALICE" '{"name":"Ivan","type":"NOOB"}'
req POST /players "$BOB" '{"name":"Petr","type":"PRO"}'

# Повторное создание профиля своим же пользователем (409)
req POST /players "$ALICE" '{"name":"Second","type":"NOOB"}'

# Некорректный тип игрока (400)
req POST /players "$ALICE" '{"name":"Bad","type":"GOD"}'

# Обычный пользователь видит только своих игроков
req GET /players "$ALICE"
req GET /players "$BOB"
req GET /players/me "$ALICE"
req GET "/players?type=PRO" "$ALICE"   # пустой список: у alice NOOB
req GET "/players?type=PRO" "$BOB"     # профиль Petr

# Администратор видит所有 игроков
req GET /players "$ADMIN"

###############################################################################
# 3. Отказ в доступе к чужим ресурсам: данные остаются неизменными (403)
###############################################################################

req GET /players/2 "$ALICE"                                     # 403, чужой игрок
req PUT /players/2 "$ALICE" '{"name":"Hacked"}'                 # 403, имя не меняется
req POST /players/2/exp "$ALICE" '{"amount":999}'               # 403, опыт не меняется
req DELETE /players/2 "$ALICE"                                  # 403, игрок не удаляется

# Проверяем, что данные bob не изменились
req GET /players/2 "$BOB"
req GET /players/2 "$ADMIN"

# Операции со своим профилем (200)
req PUT /players/1 "$ALICE" '{"name":"Ivan the Brave"}'
req POST /players/1/exp "$ALICE" '{"amount":100}'
req POST /players/1/exp "$ALICE" '{"amount":-5}'                # 400
req POST /players/1/exp "$ALICE" '{"amount":1.5}'               # 400

###############################################################################
# 4. Управление турнирами — только администратор
###############################################################################

# Попытки обычного пользователя: 403, турниры не создаются/не меняются
req POST /tournaments "$ALICE" '{"type":"NOOB","name":"User Cup","gameId":1,"minExp":0,"minPlayers":1,"duration":7}'
req POST /tournaments/1/status "$ALICE"
req PUT /tournaments/1 "$ALICE" '{"name":"Hacked Cup"}'
req DELETE /tournaments/1 "$ALICE"
req GET /admin/users "$ALICE"
req POST /admin/users "$ALICE" '{"username":"evil","password":"pass123","role":"ADMIN"}'

# Администратор создаёт турниры и смотрит их (201 / 200)
req POST /tournaments "$ADMIN" '{"type":"NOOB","name":"Noob Cup","gameId":1,"minExp":0,"minPlayers":1,"duration":7}'
req POST /tournaments "$ADMIN" '{"type":"PRO","name":"Pro League","gameId":1,"minExp":100,"minPlayers":1,"duration":14}'
req POST /tournaments "$ADMIN" '{"type":"NOOB","name":"Cascade Test","gameId":2,"minExp":0,"minPlayers":1,"duration":7}'
req GET /tournaments "$ALICE"
req GET "/tournaments?type=PRO" "$BOB"
req GET /tournaments/1 "$ADMIN"   # убеждаемся, что имя не изменено после запроса, отклонённого с 403

###############################################################################
# 5. Регистрация на турниры: только своего игрока, с проверкой предметных правил
###############################################################################

# alice пытается зарегистрировать чужого игрока (403, запись не создаётся)
req POST /registrations "$ALICE" '{"tournamentId":1,"playerId":2}'
req GET /registrations "$ADMIN"

# Свои регистрации (201)
req POST /registrations "$ALICE" '{"tournamentId":1,"playerId":1}'
req POST /registrations "$BOB" '{"tournamentId":1,"playerId":2}'

# Повторная регистрация (409)
req POST /registrations "$ALICE" '{"tournamentId":1,"playerId":1}'

# Недостаточно опыта для PRO-турнира (409: у bob 0 опыта, требуется 100)
req POST /registrations "$BOB" '{"tournamentId":2,"playerId":2}'

# bob получает опыт и регистрируется на PRO-турнир (200, 201)
req POST /players/2/exp "$BOB" '{"amount":100}'
req POST /registrations "$BOB" '{"tournamentId":2,"playerId":2}'

# Каждый видит только свои регистрации; администратор — все
req GET /registrations "$ALICE"
req GET /registrations "$BOB"
req GET /registrations "$ADMIN"

# Смена статуса турнира администратором (Open -> Going -> Finished)
req POST /tournaments/1/status "$ADMIN"
req POST /registrations "$ALICE" '{"tournamentId":1,"playerId":1}'  # 409: статус Going
req POST /tournaments/1/status "$ADMIN"
req POST /tournaments/1/status "$ADMIN"                             # 409: уже Finished

# Недостаточно участников для старта (409)
req POST /tournaments/3/status "$ADMIN"

# Удаление турнира администратором каскадно удаляет регистрации (204)
req POST /registrations "$ALICE" '{"tournamentId":3,"playerId":1}'
req DELETE /tournaments/3 "$ADMIN"
req GET /registrations "$ADMIN"

# Удаление своего игрока каскадно удаляет его регистрации (204)
req DELETE /players/2 "$BOB"
req GET /registrations "$ADMIN"
req GET /players "$ADMIN"

###############################################################################
# 6. Административные операции управления пользователями
###############################################################################

req GET /admin/users "$ADMIN"
req POST /admin/users "$ADMIN" '{"username":"charlie","password":"pass123","role":"USER"}'
req POST /admin/users "$ADMIN" '{"username":"root2","password":"pass123","role":"ADMIN"}'
req GET /auth/login "charlie:pass123"
req POST /tournaments "root2:pass123" '{"type":"NOOB","name":"Root2 Cup","gameId":1,"minExp":0,"minPlayers":0,"duration":7}'  # 201: второй админ
req PUT /admin/users/4/role "$ADMIN" '{"role":"ADMIN"}'  # повышаем charlie до администратора
req GET /auth/login "charlie:pass123"
req PUT /admin/users/4/role "$ADMIN" '{"role":"USER"}'   # понижаем обратно
req POST /tournaments "charlie:pass123" '{"type":"NOOB","name":"Denied","gameId":1,"minExp":0,"minPlayers":0,"duration":7}'    # 403
req DELETE /admin/users/5 "$ADMIN"  # удаляем root2
req GET /auth/login "root2:pass123" # 401

###############################################################################
# 7. Миграция накопленных данных и параллельные запросы
###############################################################################

# Игроки из старой схемы (до задания 4) сохраняются с owner_id = NULL и видны только
# администратору; администратор привязывает такого игрока к пользователю:
#   curl -i -u "$ADMIN" -X PUT "$BASE/admin/players/{legacyPlayerId}/owner" \
#     -H "Content-Type: application/json" -d '{"userId": 2}'
# После привязки пользователь продолжает работать со своим историческим профилем
# и его регистрациями (команда закомментирована, т.к. на чистой БД player_id=1 уже принадлежит alice).

# Два одновременных запроса на одну и ту же регистрацию: один 201, другой 409
# (защищает уникальный индекс uq_player_tournament)
echo ">>> Параллельная регистрация alice на турнир 2"
curl -i -s -u "$ALICE" -X POST "$BASE/registrations" -H "Content-Type: application/json" \
  -d '{"tournamentId":2,"playerId":1}' &
curl -i -s -u "$ALICE" -X POST "$BASE/registrations" -H "Content-Type: application/json" \
  -d '{"tournamentId":2,"playerId":1}' &
wait
echo
