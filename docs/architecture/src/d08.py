from gen import *

# Schema = backend/src/main/resources/db/migration V1 + V3 (20 tables)
HDR = {"id": "var(--er-gk)", "cand": "var(--er-gb)", "jobs": "var(--er-ga)", "ai": "var(--er-gv)", "cat": "var(--er-gg)"}
BRD = {"id": "var(--color-g4-soft)", "cand": "var(--color-accent-soft)", "jobs": "var(--color-g1-soft)", "ai": "var(--color-g2-soft)", "cat": "var(--color-g3-soft)"}

def rows_h(n): return 26 + 17 * n + 6

d = D("08-data-model", 1200, 1190,
      "TRAYECTORIA · DATA", "Data model",
      "20 PostgreSQL tables managed by Flyway migrations V1–V3.",
      "TrayectorIA · github.com/leandro-mc/trayectoria",
      "icons: none · tables drawn from the Flyway SQL",
      legend=[("n", "FK · ON DELETE CASCADE"), ("n dash", "FK · ON DELETE SET NULL")])

def table(name, dom, x, y, w, cols):
    r = "".join(f'<div class="tr"><span class="k">{k}</span><span>{esc(c)}</span></div>' for k, c in cols)
    d.raw(f'<div class="tbl" style="left:{x}px; top:{y}px; width:{w}px; border-color:{BRD[dom]}; height:{rows_h(len(cols))-6}px">'
          f'<div class="th" style="background:{HDR[dom]}">{name}</div>{r}</div>')
    return y + rows_h(len(cols))

# ---- identity & access (top band) ---------------------------------------
table("privilege", "id", 72, 116, 150, [("PK", "id"), ("UK", "name")])
table("role_privilege", "id", 254, 116, 150, [("PK FK", "role_id"), ("PK FK", "privilege_id")])
table("role", "id", 436, 116, 130, [("PK", "id"), ("UK", "name")])
table("user_role", "id", 598, 116, 150, [("PK FK", "user_id"), ("PK FK", "role_id")])
users_bottom = table("users", "id", 790, 116, 200, [("PK", "id"), ("UK", "email"), ("", "password"), ("", "enabled"), ("", "created_at")])
table("stored_image", "cat", 1022, 116, 150, [("PK", "id (uuid)"), ("FK", "owner_id"), ("UK", "owner + kind"), ("", "content_type"), ("", "data (bytea)")])

# ---- candidate side -----------------------------------------------------
table("work_experience", "cand", 30, 340, 200, [("PK", "id"), ("FK", "candidate_id"), ("", "company · position"), ("", "start · end date"), ("", "is_current")])
table("education", "cand", 30, 485, 200, [("PK", "id"), ("FK", "candidate_id"), ("", "institution · degree"), ("", "field_of_study")])
table("candidate_language", "cand", 30, 613, 200, [("PK FK", "candidate_id"), ("PK", "language"), ("", "level")])
cp_bottom = table("candidate_profile", "cand", 270, 340, 210, [("PK FK", "user_id"), ("", "first_name · last_name"), ("", "location · bio"), ("", "profile_image_url"), ("", "linkedin · github · …")])
table("candidate_skill", "cand", 270, 1030, 210, [("PK FK", "candidate_id"), ("PK FK", "skill_id")])

# ---- bridge column ------------------------------------------------------
table("saved_offer", "jobs", 540, 320, 190, [("PK FK", "candidate_id"), ("PK FK", "job_offer_id"), ("", "saved_at")])
table("job_application", "jobs", 540, 431, 190, [("PK", "id"), ("FK", "candidate_id"), ("FK", "job_offer_id"), ("FK", "curriculum_id"), ("", "status"), ("UK", "candidate + offer")])
table("generated_curriculum", "ai", 540, 609, 190, [("PK", "id"), ("FK", "candidate_id"), ("FK", "job_offer_id"), ("", "content (jsonb)"), ("", "is_ai_generated")])
table("simulated_interview", "ai", 540, 754, 190, [("PK", "id"), ("FK", "candidate_id"), ("FK", "job_offer_id"), ("", "status"), ("", "completed_at")])
table("interview_message", "ai", 540, 899, 190, [("PK", "id"), ("FK", "interview_id"), ("", "role"), ("", "content")])
table("skill", "cat", 540, 1030, 190, [("PK", "id"), ("UK", "name"), ("", "type")])

# ---- company side -------------------------------------------------------
table("company_profile", "jobs", 790, 320, 200, [("PK FK", "user_id"), ("", "company_name"), ("", "industry"), ("", "website · logo_url"), ("", "location")])
jo_bottom = table("job_offer", "jobs", 790, 480, 200, [("PK", "id"), ("FK", "company_id"), ("", "title · description"), ("", "status · mode · type"), ("", "requires_interview"), ("", "interview_instructions"), ("", "created · expires")])
table("job_offer_skill", "jobs", 790, 1030, 200, [("PK FK", "job_offer_id"), ("PK FK", "skill_id")])

# ---- relations (child end = crow, parent end = bar) ---------------------
Y = 151
d.link(f"M254 {Y} H222", "crow", "tee"); d.link(f"M404 {Y} H436", "crow", "tee")
d.link(f"M598 {Y} H566", "crow", "tee"); d.link(f"M748 {Y} H790", "crow", "tee")
d.link(f"M1022 {Y} H990", "crow", "tee")
d.link("M820 233 V275 H375 V340", "tee", "tee")           # users 1:1 candidate_profile
d.link("M890 233 V320", "tee", "tee")                      # users 1:1 company_profile
d.link("M890 480 V437", "crow", "tee")                     # job_offer -> company_profile
# candidate details -> candidate_profile (bus x=250)
for y in (375, 520, 648): d.link(f"M230 {y} H250", "crow")
d.link("M250 375 V648"); d.link("M250 375 H270", None, "tee")
# bridges: left bus (candidate_profile) and right bus (job_offer)
anch = {"saved": 355, "app": 466, "cv": 644, "int": 789}
for y in anch.values(): d.link(f"M540 {y} H505", "crow")
d.link("M505 355 V789"); d.link("M505 375 H480", None, "tee")
for k, y in anch.items(): d.link(f"M730 {y} H755", "crow", dash=(k == "cv"))
d.link("M755 355 V789"); d.link("M755 515 H790", None, "tee")
d.link("M635 565 V609", "crow", "tee", dash=True)          # application.curriculum_id SET NULL
d.link("M635 899 V871", "crow", "tee")                     # message -> interview
# skills
d.link("M375 1030 V457", "crow", "tee"); d.link("M890 1030 V631", "crow", "tee")
d.link("M480 1065 H540", "crow", "tee"); d.link("M790 1065 H730", "crow", "tee")

d.raw('<div class="note" style="left:36px; top:1135px;">crow’s foot = many · bar = one</div>')
d.raw('<div class="chips"><span><i style="background:var(--er-gk)"></i>identity</span><span><i style="background:var(--er-gb)"></i>candidate</span>'
      '<span><i style="background:var(--er-ga)"></i>companies &amp; jobs</span><span><i style="background:var(--er-gv)"></i>AI</span><span><i style="background:var(--er-gg)"></i>catalog · media</span></div>')
print(d.write())
