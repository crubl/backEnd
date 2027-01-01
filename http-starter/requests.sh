#!/usr/bin/env bash
# Задание 4. Управление доступом: проверка API от лица пользователей с разными полномочиями.
#
# Перед прогоном используйте чистую БД (Flyway применит миграции V1-V4).
# Запуск сервиса с явно заданными учётными данными администратора (в приложении пароль не хранится):
#   APP_ADMIN_USERNAME=admin APP_ADMIN_PASSWORD='AdminPass_123!' mvn spring-boot:run
# Сервису нужна PostgreSQL 18 на localhost:5432, БД tournament_db.
# Аутентификация: HTTP Basic (-u login:password), сессии не используются (STATELESS).
#
# Учётные данные администратора для этого скрипта можно переопределить переменными:
#   ADMIN_LOGIN=admin ADMIN_PASSWORD='AdminPass_123!' ./requests.sh
#
# Ожидаемые ID при чистой БД:
#   users: admin=1, alice=2, bob=3, charlie=4, root2=5, noobcheck=6, root3=7
#   players: alice=1, bob=2, noobcheck=3
#   tournaments: 1 (Noob Cup), 2 (Pro League), 3 (Cascade Test), 4 (Root2 Cup),
#                5-7 (турниры для проверки лимита активных турниров)

set -u
BASE="${BASE:-http://localhost:8080}"

ADMIN_LOGIN="${ADMIN_LOGIN:-admin}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-AdminPass_123!}"
ALICE="alice:pass123"
BOB="bob:pass123"
CHARLIE="charlie:pass123"
ROOT2="root2:pass123"
ROOT3="root3:pass123"
NOOBCHECK="noobcheck:pass123"
ADMIN="$ADMIN_LOGIN:$ADMIN_PASSWORD"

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
# Двоеточие запрещено: иначе пользователь не сможет авторизоваться через HTTP Basic (RFC 7617)
req POST /auth/register "" '{"username":"a:b","password":"pass123"}'
req POST /auth/register "" '{"username":"with space","password":"pass123"}'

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

# Администратор видит всех игроков
req GET /players "$ADMIN"

# Нельзя привязать игрока к пользователю, у которого уже есть профиль (409, владелец не меняется)
req PUT /admin/players/1/owner "$ADMIN" '{"userId":3}'
req GET /players/1 "$ALICE"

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

# Некорректные данные турнира и отсутствующие сущности (400 / 404)
req POST /tournaments "$ADMIN" '{"type":"NOOB","name":"Bad Cup","gameId":1,"minExp":0,"minPlayers":0,"duration":7}'   # 400: minPlayers < 1
req POST /tournaments "$ADMIN" '{"type":"NOOB","name":"Bad Cup","gameId":1,"minExp":0,"minPlayers":1,"duration":0}'   # 400: duration <= 0
req POST /tournaments "$ADMIN" '{"type":"NOOB","name":"Bad Cup","gameId":0,"minExp":0,"minPlayers":1,"duration":7}'   # 400: gameId <= 0
req POST /tournaments "$ADMIN" '{"type":"UNKNOWN","name":"Bad Cup","gameId":1,"minExp":0,"minPlayers":1,"duration":7}' # 400
req GET /tournaments/999 "$ADMIN"   # 404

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

# Несуществующий турнир (404) и несуществующий игрок (404)
req POST /registrations "$ALICE" '{"tournamentId":999,"playerId":1}'
req POST /registrations "$ALICE" '{"tournamentId":1,"playerId":999}'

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

# Некорректные данные администратора (400 / 409)
req POST /admin/users "$ADMIN" '{"username":"x:y","password":"pass123","role":"USER"}'
req POST /admin/users "$ADMIN" '{"username":"badrole","password":"pass123","role":"GOD"}'
req POST /admin/users "$ADMIN" '{"username":"bob","password":"pass123","role":"USER"}'   # 409: username занят
req PUT /admin/users/999/role "$ADMIN" '{"role":"USER"}'                                 # 404
req DELETE /admin/users/999 "$ADMIN"                                                     # 404
req PUT /admin/users/4/role "$ADMIN" '{}'                                                # 400: role обязательна
req PUT /admin/players/999/owner "$ADMIN" '{"userId":2}' # 404: игрок не найден

# Администратор не может удалить себя или снять с себя роль администратора (409)
req PUT /admin/users/1/role "$ADMIN" '{"role":"USER"}'
req DELETE /admin/users/1 "$ADMIN"

# Снятие роли с другого администратора допустимо, пока остаётся хотя бы один администратор
req PUT /admin/users/5/role "$ADMIN" '{"role":"USER"}'          # 200: root2 становится USER
req POST /tournaments "$ROOT2" '{"type":"NOOB","name":"Denied","gameId":1,"minExp":0,"minPlayers":0,"duration":7}'  # 403
req PUT /admin/users/5/role "$ADMIN" '{"role":"ADMIN"}'         # 200: возвращаем ADMIN
req POST /tournaments "$ROOT2" '{"type":"NOOB","name":"Root2 Cup","gameId":1,"minExp":0,"minPlayers":1,"duration":7}'  # 201

req GET /auth/login "$CHARLIE"
req PUT /admin/users/4/role "$ADMIN" '{"role":"ADMIN"}'         # 200: повышаем charlie
req GET /admin/users "$CHARLIE"                                 # 200: теперь доступ администратора
req PUT /admin/users/4/role "$ADMIN" '{"role":"USER"}'          # 200: понижаем обратно
req POST /tournaments "$CHARLIE" '{"type":"NOOB","name":"Denied","gameId":1,"minExp":0,"minPlayers":0,"duration":7}'  # 403

req DELETE /admin/users/5 "$ADMIN"                              # 204: удаляем root2
req GET /auth/login "$ROOT2"                                    # 401

###############################################################################
# 7. Миграция накопленных данных
###############################################################################

# Игроки из старой схемы (до задания 4) сохраняются с owner_id = NULL и видны только
# администратору; администратор привязывает такого игрока к пользователю:
#   curl -i -u "$ADMIN" -X PUT "$BASE/admin/players/{legacyPlayerId}/owner" \
#     -H "Content-Type: application/json" -d '{"userId": 2}'
# После привязки пользователь продолжает работать со своим историческим профилем
# и его регистрациями (команда закомментирована, т.к. на чистой БД player_id=1 уже принадлежит alice).

###############################################################################
# 8. Параллельная регистрация на турнир: один 201, другой 409
###############################################################################

# Два одновременных запроса на одну и ту же регистрацию: один 201, другой 409
# (блокировки строк игрока/турнира + уникальный индекс uq_player_tournament)
echo ">>> Параллельная регистрация alice на турнир 2"
curl -i -s -u "$ALICE" -X POST "$BASE/registrations" -H "Content-Type: application/json" \
  -d '{"tournamentId":2,"playerId":1}' &
curl -i -s -u "$ALICE" -X POST "$BASE/registrations" -H "Content-Type: application/json" \
  -d '{"tournamentId":2,"playerId":1}' &
wait
echo

###############################################################################
# 9. Лимит активных турниров игрока: NOOB — не более 2
###############################################################################

req POST /auth/register "" '{"username":"noobcheck","password":"pass123"}'
req POST /players "$NOOBCHECK" '{"name":"Noob Limit","type":"NOOB"}'   # player id=3
req POST /tournaments "$ADMIN" '{"type":"NOOB","name":"Limit Cup 1","gameId":1,"minExp":0,"minPlayers":1,"duration":7}'  # id=5
req POST /tournaments "$ADMIN" '{"type":"NOOB","name":"Limit Cup 2","gameId":1,"minExp":0,"minPlayers":1,"duration":7}'  # id=6
req POST /tournaments "$ADMIN" '{"type":"NOOB","name":"Limit Cup 3","gameId":1,"minExp":0,"minPlayers":1,"duration":7}'  # id=7
req POST /registrations "$NOOBCHECK" '{"tournamentId":5,"playerId":3}' # 201 (активный турнир 1)
req POST /registrations "$NOOBCHECK" '{"tournamentId":6,"playerId":3}' # 201 (активный турнир 2)
req POST /registrations "$NOOBCHECK" '{"tournamentId":7,"playerId":3}' # 409: лимит активных турниров (2)

###############################################################################
# 10. Параллельное снятие роли ADMIN двумя администраторами
###############################################################################

# Создаём второго администратора root3 (id=7) и одновременно пытаемся снять роли
# друг с друга. Один запрос должен завершиться успешно (200), второй — отказом
# (409 или 403), в системе обязательно остаётся хотя бы один администратор.
req POST /admin/users "$ADMIN" '{"username":"root3","password":"pass123","role":"ADMIN"}'
echo ">>> Параллельное взаимное снятие роли ADMIN: admin -> root3 и root3 -> admin"
curl -s -o /dev/null -w "admin -> root3: %{http_code}\n" \
  -u "$ADMIN" -X PUT "$BASE/admin/users/7/role" \
  -H "Content-Type: application/json" -d '{"role":"USER"}' &
curl -s -o /dev/null -w "root3 -> admin: %{http_code}\n" \
  -u "$ROOT3" -X PUT "$BASE/admin/users/1/role" \
  -H "Content-Type: application/json" -d '{"role":"USER"}' &
wait
echo
echo ">>> Проверка: один из администраторов остался (200 у оставшегося администратора и 403 у понижённого)"
curl -s -o /dev/null -w "GET /admin/users под admin: %{http_code}\n" -u "$ADMIN" "$BASE/admin/users"
curl -s -o /dev/null -w "GET /admin/users под root3: %{http_code}\n" -u "$ROOT3" "$BASE/admin/users"
echo
