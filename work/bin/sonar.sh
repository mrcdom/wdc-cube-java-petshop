#!/bin/bash
# The code's analysis: ./work/bin/sonar.sh [java|web]   (both by default)
#
# Starts the local SonarQube (compose profile `quality`, 127.0.0.1:9010), makes its credentials once (work/config/
# sonar.admin and sonar.token, never committed), rebuilds the profiles "Patas & Cia" from quality/sonar-rules.json
# (the Sonar way, with the project's changes) and the quality gate "Patas & Cia" from the same file, analyses the Java
# (Maven) and the web client (@sonar/scan), and writes what it found and the gate's verdict to work/temp/sonar/
# (issues.json, issues.md). The analysis' exclusions go into the projects' settings on the server too, for the IDE's
# connected mode. It reports; it fails no build, a gate that failed included.
#
# Needs Docker, a Java 25 JDK (JAVA25_HOME, or JAVA_HOME), Node (npx), python3 and curl.
set -euo pipefail

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
WORK_DIR="$( cd "$SCRIPT_DIR/.." && pwd )"
PROJECT_ROOT="$( cd "$WORK_DIR/.." && pwd )"
PORT="${PETSHOP_SONAR_PORT:-9010}"
URL="http://127.0.0.1:$PORT"
ADMIN_FILE="$WORK_DIR/config/sonar.admin"
TOKEN_FILE="$WORK_DIR/config/sonar.token"
OUT_DIR="$WORK_DIR/temp/sonar"
WHAT="${1:-all}"

export JAVA_HOME="${JAVA25_HOME:-$JAVA_HOME}"

# :: The server

echo "SonarQube at $URL..."
(cd "$PROJECT_ROOT" && docker compose --profile quality up -d sonarqube >/dev/null)
for _ in $(seq 1 120); do
    if curl -sf "$URL/api/system/status" | grep -q '"status":"UP"'; then
        break
    fi
    sleep 2
done
curl -sf "$URL/api/system/status" | grep -q '"status":"UP"' || { echo "SonarQube did not come up" >&2; exit 1; }

# the admin's password, once: the first start's admin/admin is changed to one of its own
if [ ! -f "$ADMIN_FILE" ]; then
    PASSWORD="Ps-$(openssl rand -hex 12)-9"
    curl -sf -u admin:admin -X POST "$URL/api/users/change_password" \
        --data-urlencode "login=admin" --data-urlencode "previousPassword=admin" \
        --data-urlencode "password=$PASSWORD" >/dev/null
    (umask 077 && printf '%s\n' "$PASSWORD" > "$ADMIN_FILE")
fi
ADMIN="admin:$(cat "$ADMIN_FILE")"

# the analyses' token, once (again when the server's data was dropped)
if [ ! -f "$TOKEN_FILE" ] || ! curl -sf -u "$(cat "$TOKEN_FILE"):" "$URL/api/authentication/validate" \
        | grep -q '"valid":true'; then
    TOKEN="$(curl -sf -u "$ADMIN" -X POST "$URL/api/user_tokens/generate" \
        --data-urlencode "name=petshop-$(date +%Y%m%d%H%M%S)" | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')"
    (umask 077 && printf '%s\n' "$TOKEN" > "$TOKEN_FILE")
fi
TOKEN="$(cat "$TOKEN_FILE")"

# :: The rules: each language's "Patas & Cia", the Sonar way with quality/sonar-rules.json's changes

python3 - "$URL" "$ADMIN" "$PROJECT_ROOT/quality/sonar-rules.json" <<'EOF'
import base64, json, sys, urllib.parse, urllib.request

url, admin, rules_file = sys.argv[1], sys.argv[2], sys.argv[3]
auth = "Basic " + base64.b64encode(admin.encode()).decode()
NAME, BASE = "Patas & Cia", "Sonar way"

def call(method, path, **params):
    data = urllib.parse.urlencode(params).encode() if method == "POST" else None
    query = "" if method == "POST" else "?" + urllib.parse.urlencode(params)
    request = urllib.request.Request(url + path + query, data=data, method=method, headers={"Authorization": auth})
    with urllib.request.urlopen(request) as answer:
        body = answer.read()
        return json.loads(body) if body else {}

def profile(language, name):
    found = call("GET", "/api/qualityprofiles/search", language=language, qualityProfile=name)["profiles"]
    return found[0] if found else None

for language, changes in json.load(open(rules_file))["profiles"].items():
    base = profile(language, BASE)
    if base is None:
        print(f"  {language}: no {BASE} on the server, skipped")
        continue
    # rebuilt from the Sonar way on each run: the server holds what the repository says, nothing more
    call("POST", "/api/qualityprofiles/set_default", language=language, qualityProfile=BASE)
    old = profile(language, NAME)
    if old is not None:
        call("POST", "/api/qualityprofiles/delete", language=language, qualityProfile=NAME)
    own = call("POST", "/api/qualityprofiles/copy", fromKey=base["key"], toName=NAME)["key"]
    for rule in changes.get("deactivate", []):
        call("POST", "/api/qualityprofiles/deactivate_rule", key=own, rule=rule["rule"])
    for rule in changes.get("activate", []):
        params = {"key": own, "rule": rule["rule"]}
        if "severity" in rule:
            params["severity"] = rule["severity"]
        if "params" in rule:
            params["params"] = ";".join(f"{k}={v}" for k, v in rule["params"].items())
        call("POST", "/api/qualityprofiles/activate_rule", **params)
    call("POST", "/api/qualityprofiles/set_default", language=language, qualityProfile=NAME)
    print(f"  {language}: {NAME}, {len(changes.get('deactivate', []))} off, {len(changes.get('activate', []))} on or changed")
EOF

# :: The quality gate: "Patas & Cia", the default one, from quality/sonar-rules.json's gate

python3 - "$URL" "$ADMIN" "$PROJECT_ROOT/quality/sonar-rules.json" <<'EOF2'
import base64, json, sys, urllib.parse, urllib.request

url, admin, rules_file = sys.argv[1], sys.argv[2], sys.argv[3]
auth = "Basic " + base64.b64encode(admin.encode()).decode()
BASE = "Sonar way"
gate = json.load(open(rules_file))["gate"]

def call(method, path, **params):
    data = urllib.parse.urlencode(params).encode() if method == "POST" else None
    query = "" if method == "POST" else "?" + urllib.parse.urlencode(params)
    request = urllib.request.Request(url + path + query, data=data, method=method, headers={"Authorization": auth})
    with urllib.request.urlopen(request) as answer:
        body = answer.read()
        return json.loads(body) if body else {}

# rebuilt on each run, as the profiles: the default gate cannot go, so the Sonar way is the default meanwhile
call("POST", "/api/qualitygates/set_as_default", name=BASE)
if any(each["name"] == gate["name"] for each in call("GET", "/api/qualitygates/list")["qualitygates"]):
    call("POST", "/api/qualitygates/destroy", name=gate["name"])
call("POST", "/api/qualitygates/create", name=gate["name"])
# a new gate comes with the Sonar way's conditions on the new code: only the file's stay
for condition in call("GET", "/api/qualitygates/show", name=gate["name"]).get("conditions", []):
    call("POST", "/api/qualitygates/delete_condition", id=condition["id"])
for condition in gate["conditions"]:
    call("POST", "/api/qualitygates/create_condition", gateName=gate["name"], metric=condition["metric"],
         op=condition["op"], error=condition["error"])
call("POST", "/api/qualitygates/set_as_default", name=gate["name"])
print(f"  the gate: {gate['name']}, {len(gate['conditions'])} conditions")
EOF2

# :: The analyses

mkdir -p "$OUT_DIR"
TASKS=()

if [ "$WHAT" = all ] || [ "$WHAT" = java ]; then
    echo "Analysing the Java..."
    (cd "$PROJECT_ROOT/sources" && mvn -q -DskipTests install \
        org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
        -Dsonar.host.url="$URL" -Dsonar.token="$TOKEN" -Dsonar.qualitygate.wait=false) \
        > "$OUT_DIR/java.log" 2>&1 || { tail -30 "$OUT_DIR/java.log" >&2; exit 1; }
    TASKS+=("$(sed -n 's/^ceTaskId=//p' "$PROJECT_ROOT/sources/target/sonar/report-task.txt")")
fi

if [ "$WHAT" = all ] || [ "$WHAT" = web ]; then
    echo "Analysing the web client..."
    # on the host: its Node, and the framework's clone the tsconfig reaches (the scanner's image has neither)
    (cd "$PROJECT_ROOT/sources/petshop.web" && npx -y @sonar/scan@5.1.0 \
        -Dsonar.host.url="$URL" -Dsonar.token="$TOKEN") \
        > "$OUT_DIR/web.log" 2>&1 || { tail -30 "$OUT_DIR/web.log" >&2; exit 1; }
    TASKS+=("$(sed -n 's/^ceTaskId=//p' "$PROJECT_ROOT/sources/petshop.web/.scannerwork/report-task.txt")")
fi

# the server processes each report on its own: its issues are there once the tasks end
for task in "${TASKS[@]}"; do
    for _ in $(seq 1 150); do
        status="$(curl -sf -u "$TOKEN:" "$URL/api/ce/task?id=$task" | python3 -c 'import json,sys; print(json.load(sys.stdin)["task"]["status"])')"
        case "$status" in SUCCESS) break ;; FAILED|CANCELED) echo "The analysis $task: $status" >&2; exit 1 ;; esac
        sleep 2
    done
done

# :: The exclusions, kept on the server too: the IDE's connected mode (SonarQube for IDE) reads a project's settings
# there, not the analysis' parameters, so it leaves out what the analysis leaves out

python3 - "$URL" "$ADMIN" "$PROJECT_ROOT/sources/pom.xml" "$PROJECT_ROOT/sources/petshop.web/sonar-project.properties" <<'EOF2'
import base64, json, re, sys, urllib.parse, urllib.request
import xml.etree.ElementTree as ET

url, admin, pom, web = sys.argv[1:5]
auth = "Basic " + base64.b64encode(admin.encode()).decode()

def call(path, pairs):
    request = urllib.request.Request(url + path, data=urllib.parse.urlencode(pairs).encode(), method="POST",
                                     headers={"Authorization": auth})
    urllib.request.urlopen(request).read()

ns = {"m": "http://maven.apache.org/POM/4.0.0"}
props = {child.tag.split("}")[1]: (child.text or "").strip()
         for child in ET.parse(pom).getroot().find("m:properties", ns)}
web_exclusions = [line.split("=", 1)[1].strip() for line in open(web) if line.startswith("sonar.exclusions=")]
web_exclusions = [each for line in web_exclusions for each in line.split(",") if each]

# the Java project: the pom's, and the web's generated files the IDE's root project holds
java_exclusions = [each for each in props.get("sonar.exclusions", "").split(",") if each]
java_exclusions += ["**/petshop.web/" + each for each in web_exclusions]
criteria = []
for name in [each for each in props.get("sonar.issue.ignore.multicriteria", "").split(",") if each]:
    prefix = "sonar.issue.ignore.multicriteria." + name + "."
    criteria.append(json.dumps({"ruleKey": props[prefix + "ruleKey"], "resourceKey": props[prefix + "resourceKey"]}))

projects = [("petshop", java_exclusions, criteria), ("petshop-web", web_exclusions, [])]
for project, exclusions, multicriteria in projects:
    if exclusions:
        call("/api/settings/set", [("component", project), ("key", "sonar.exclusions")]
             + [("values", each) for each in exclusions])
    if multicriteria:
        call("/api/settings/set", [("component", project), ("key", "sonar.issue.ignore.multicriteria")]
             + [("fieldValues", each) for each in multicriteria])
    print(f"  {project}: {len(exclusions)} exclusions, {len(multicriteria)} exceptions by kind of file, on the server")
EOF2

# :: What it found

python3 - "$URL" "$TOKEN" "$OUT_DIR" <<'EOF'
import base64, collections, json, sys, urllib.error, urllib.parse, urllib.request

url, token, out = sys.argv[1], sys.argv[2], sys.argv[3]
auth = "Basic " + base64.b64encode((token + ":").encode()).decode()

def get(path, **params):
    request = urllib.request.Request(url + path + "?" + urllib.parse.urlencode(params), headers={"Authorization": auth})
    with urllib.request.urlopen(request) as answer:
        return json.load(answer)

issues, rules = [], {}
for project in ("petshop", "petshop-web"):
    page = 1
    while True:
        found = get("/api/issues/search", componentKeys=project, resolved="false", ps=500, p=page,
                    additionalFields="rules")
        issues += found["issues"]
        rules.update({rule["key"]: rule["name"] for rule in found.get("rules", [])})
        if page * 500 >= min(found["paging"]["total"], 10000):
            break
        page += 1
hotspots = []
for project in ("petshop", "petshop-web"):
    hotspots += get("/api/hotspots/search", project=project, ps=500, status="TO_REVIEW").get("hotspots", [])

# the gate's verdict on each project: what it reports, never a failure of this script
verdicts = {}
for project in ("petshop", "petshop-web"):
    try:
        verdicts[project] = get("/api/qualitygates/project_status", projectKey=project)["projectStatus"]
    except urllib.error.HTTPError:
        verdicts[project] = {"status": "NONE", "conditions": []}

json.dump({"issues": issues, "rules": rules, "hotspots": hotspots, "gate": verdicts}, open(f"{out}/issues.json", "w"),
          indent=2)

WORD = {"OK": "passed", "ERROR": "FAILED", "NONE": "not analysed"}
gate_lines = []
for project, verdict in verdicts.items():
    failed = [c for c in verdict.get("conditions", []) if c.get("status") == "ERROR"]
    detail = "; ".join(f"{c['metricKey']} {c.get('actualValue', '?')} ({c['comparator']} {c['errorThreshold']})"
                       for c in failed)
    gate_lines.append(f"{project}: {WORD.get(verdict['status'], verdict['status'])}" + (f" — {detail}" if detail else ""))

by_rule = collections.defaultdict(list)
for issue in issues:
    by_rule[issue["rule"]].append(issue)
lines = [f"# The code's analysis: {len(issues)} issues, {len(hotspots)} security hotspots to review", "",
         "The quality gate \"Patas & Cia\":", ""] + [f"- {line}" for line in gate_lines] + [""]
for rule, found in sorted(by_rule.items(), key=lambda item: -len(item[1])):
    severity = found[0].get("severity", "")
    lines.append(f"## {rule} ({len(found)}, {severity}): {rules.get(rule, '')}")
    for issue in found:
        where = issue["component"].split(":", 1)[-1]
        lines.append(f"- `{where}:{issue.get('line', '')}` {issue['message']}")
    lines.append("")
if hotspots:
    lines.append("## Security hotspots")
    for spot in hotspots:
        lines.append(f"- `{spot['component'].split(':', 1)[-1]}:{spot.get('line', '')}` {spot['message']}")
open(f"{out}/issues.md", "w").write("\n".join(lines) + "\n")
print(f"{len(issues)} issues in {len(by_rule)} rules, {len(hotspots)} hotspots: {out}/issues.md")
for line in gate_lines:
    print(f"The gate, {line}")
EOF
echo "The dashboards: $URL (admin's password in work/config/sonar.admin)"
