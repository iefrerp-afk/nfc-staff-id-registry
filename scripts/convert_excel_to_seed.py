#!/usr/bin/env python3
"""
Converts Complete_Master_Staff_Enrollment_Registry_v2.2.xlsx (7-sheet v2.2 format)
— or upgrades the earlier 5-sheet v1 workbook with confirmed v2.2 HR rules —
into app/src/main/assets/seed_registry.json (schemaVersion = 2).

Usage:
    python scripts/convert_excel_to_seed.py Complete_Master_Staff_Enrollment_Registry_v2.2.xlsx app/src/main/assets/seed_registry.json
"""

import json
import sys
from pathlib import Path
import openpyxl
import pandas as pd


CONFIRMED_RECENT_LEFT_IDS = {179, 316}
CONFIRMED_ACTIVE_IDS = {146}
P1_OVERWRITE_IDS = {11, 155}
P2_FORMER_LEFT_IDS = {17, 18, 25, 52}
P2_VERIFY_IDS = {20, 63}


def clean_str(val, default=""):
    if val is None or (isinstance(val, float) and pd.isna(val)):
        return default
    text = str(val).strip()
    return text if text else default


def clean_int(val, default=0):
    if val is None or (isinstance(val, float) and pd.isna(val)):
        return default
    try:
        return int(float(str(val).strip()))
    except (ValueError, TypeError):
        return default


def clean_nullable_int(val):
    if val is None or (isinstance(val, float) and pd.isna(val)):
        return None
    s = str(val).strip()
    if not s or s == "-":
        return None
    try:
        return int(float(s))
    except (ValueError, TypeError):
        return None


def normalize_machine_flag(val):
    s = clean_str(val, "Missing").lower()
    if s in ("yes", "y", "true", "1"):
        return "Yes"
    return "Missing"


def build_header_map(ws, header_row=1):
    headers = {}
    for c in range(1, ws.max_column + 1):
        val = clean_str(ws.cell(header_row, c).value).lower()
        if val:
            headers[val] = c
    return headers


def find_col(hmap, *candidates):
    for cand in candidates:
        c_low = cand.lower()
        for h, col_idx in hmap.items():
            if c_low in h:
                return col_idx
    return None


def default_conflict_priority(cid: int) -> str:
    if cid in P1_OVERWRITE_IDS:
        return "P1 — URGENT (Both Active)"
    if cid in P2_FORMER_LEFT_IDS:
        return "P2 — Former Owner Left"
    if cid in P2_VERIFY_IDS:
        return "P2 — Verify Former vs New"
    return "P3 — Vacated Slot Reused"


def default_original_owner_status(cid: int) -> str:
    if cid in P1_OVERWRITE_IDS:
        return "Active (Both Staff Active)"
    if cid in P2_FORMER_LEFT_IDS:
        return "Left (Former Owner)"
    if cid in P2_VERIFY_IDS:
        return "Verify (Former vs New)"
    return "Vacated / Duplicate Low Slot"


def derive_historical_employment_status(pno: int, registry_status: str) -> str:
    if pno in CONFIRMED_RECENT_LEFT_IDS:
        return "Left / Inactive"
    if pno in CONFIRMED_ACTIVE_IDS:
        return "Active"
    if registry_status in (
        "Official Active (Synced All 3)",
        "Official — Missing on Machine(s)",
        "Other Active Staff",
    ):
        return "Active"
    if registry_status == "Inactive / Former — Do Not Reuse":
        return "Left / Inactive"
    if registry_status == "Empty / Numeric Slot — Reserved":
        return "Unused Slot"
    if registry_status == "DUPLICATE Low ID — DO NOT USE":
        return "Duplicate Slot"
    if registry_status == "OVERWRITTEN Conflict — Fix First":
        return "Active (ID Overwritten)" if pno in P1_OVERWRITE_IDS else "Left (Former Owner)"
    if registry_status == "Verify Owner":
        return "Verify (Former vs New)"
    return "Active"


def convert_workbook(excel_path: Path, output_json_path: Path) -> dict:
    xls = pd.ExcelFile(excel_path)
    required_base = {
        "Staff_Master",
        "Dashboard_Summary",
        "Complete_All_451_IDs",
        "New_Staff_Enrollment_525Plus",
        "Do_Not_Use_and_Missing_IDs",
    }
    missing = required_base - set(xls.sheet_names)
    if missing:
        raise ValueError(f"Missing required worksheet(s): {sorted(missing)}")

    wb = openpyxl.load_workbook(excel_path, data_only=True)

    # 1. Staff_Master (272 rows — supports both 13-col v2.2 and 11-col v1)
    ws_master = wb["Staff_Master"]
    hm1 = build_header_map(ws_master, 1)
    col_sr = find_col(hm1, "sr. no", "sr no") or 1
    col_pno = find_col(hm1, "personal no") or 2
    col_name = find_col(hm1, "staff name") or 3
    col_desig = find_col(hm1, "designation") or 4
    col_dept = find_col(hm1, "department") or 5
    col_emp_status = find_col(hm1, "employment status")
    col_exit_date = find_col(hm1, "exit date")
    col_tier = find_col(hm1, "roster tier") or 6
    col_af4c = find_col(hm1, "af4c") or 7
    col_ckpg = find_col(hm1, "ckpg") or 8
    col_jym = find_col(hm1, "jym") or 9
    col_sync = find_col(hm1, "machine sync status", "sync status") or 10
    col_notes = find_col(hm1, "notes") or 11

    staff_master = []
    for r in range(2, ws_master.max_row + 1):
        pno = clean_nullable_int(ws_master.cell(r, col_pno).value)
        if pno is None:
            continue
        emp_status = clean_str(ws_master.cell(r, col_emp_status).value) if col_emp_status else ""
        if not emp_status:
            emp_status = "Left" if pno in CONFIRMED_RECENT_LEFT_IDS else "Active"
        if pno in CONFIRMED_ACTIVE_IDS:
            emp_status = "Active"
        exit_date = clean_str(ws_master.cell(r, col_exit_date).value) if col_exit_date else ""
        notes = clean_str(ws_master.cell(r, col_notes).value)
        if pno == 316 and "URGENT SECURITY" not in notes:
            notes = (
                "URGENT SECURITY: Confirmed Left. Admin on AF4C & CKPG — verify 2nd active Admin alongside ID 270 "
                "(Mr. Waqas Irshad), revoke Admin, wipe FP/Face/PIN on all 3 machines, rotate Comm Key. Lock ID 316 forever."
            )
        elif pno == 179 and "Confirmed Left" not in notes:
            notes = "Confirmed Left — wipe FP/Face/PIN on AF4C, CKPG & JYM. Lock ID 179 forever (do not reuse)."

        staff_master.append({
            "srNo": clean_int(ws_master.cell(r, col_sr).value, len(staff_master) + 1),
            "personalNo": pno,
            "staffName": clean_str(ws_master.cell(r, col_name).value),
            "designation": clean_str(ws_master.cell(r, col_desig).value),
            "department": clean_str(ws_master.cell(r, col_dept).value, "Other / Verify"),
            "employmentStatus": emp_status,
            "exitDate": exit_date,
            "rosterTier": clean_str(ws_master.cell(r, col_tier).value, "Official Master"),
            "onAf4c": normalize_machine_flag(ws_master.cell(r, col_af4c).value),
            "onCkpg": normalize_machine_flag(ws_master.cell(r, col_ckpg).value),
            "onJym": normalize_machine_flag(ws_master.cell(r, col_jym).value),
            "machineSyncStatus": clean_str(ws_master.cell(r, col_sync).value, "Synced All 3"),
            "notes": notes,
            "biometricsWipedAf4c": False,
            "biometricsWipedCkpg": False,
            "biometricsWipedJym": False,
            "adminRevoked": False,
        })

    # 2. Complete_All_451_IDs (451 rows — supports 14-col v2.2 and 12-col v1)
    ws_all = wb["Complete_All_451_IDs"]
    hm3 = build_header_map(ws_all, 1)
    h_pno = find_col(hm3, "personal no") or 1
    h_name = find_col(hm3, "recommended clean name", "clean name") or 2
    h_dept = find_col(hm3, "department") or 3
    h_desig = find_col(hm3, "designation") or 4
    h_emp = find_col(hm3, "employment status")
    h_exit = find_col(hm3, "exit date")
    h_status = find_col(hm3, "registry status") or 5
    h_af4c = find_col(hm3, "af4c") or 6
    h_ckpg = find_col(hm3, "ckpg") or 7
    h_jym = find_col(hm3, "jym") or 8
    h_pdf = find_col(hm3, "oct-nov pdf name", "pdf name") or 9
    h_days = find_col(hm3, "oct-nov days", "days") or 10
    h_admin = find_col(hm3, "admin role") or 11
    h_guide = find_col(hm3, "guidance") or 12

    historical_ids = []
    for r in range(2, ws_all.max_row + 1):
        pno = clean_nullable_int(ws_all.cell(r, h_pno).value)
        if pno is None:
            continue
        reg_status = clean_str(ws_all.cell(r, h_status).value)
        emp_status = clean_str(ws_all.cell(r, h_emp).value) if h_emp else ""
        if not emp_status:
            emp_status = derive_historical_employment_status(pno, reg_status)
        exit_date = clean_str(ws_all.cell(r, h_exit).value) if h_exit else ""
        guidance = clean_str(ws_all.cell(r, h_guide).value)
        if pno == 316:
            reg_status = "Inactive / Former — Do Not Reuse"
            guidance = "URGENT: Confirmed Left (Admin on AF4C & CKPG). Revoke Admin, wipe FP/Face/PIN on all 3 machines, rotate Comm Key; lock ID 316 forever."
        elif pno == 179:
            reg_status = "Inactive / Former — Do Not Reuse"
            guidance = "Confirmed Left. Wipe FP/Face/PIN on AF4C, CKPG & JYM; lock ID 179 forever (never reuse)."

        historical_ids.append({
            "personalNo": pno,
            "recommendedCleanName": clean_str(ws_all.cell(r, h_name).value),
            "department": clean_str(ws_all.cell(r, h_dept).value, "Unassigned / OUR COMPANY"),
            "designation": clean_str(ws_all.cell(r, h_desig).value),
            "employmentStatus": emp_status,
            "exitDate": exit_date,
            "registryStatus": reg_status,
            "af4cName": clean_str(ws_all.cell(r, h_af4c).value, "MISSING"),
            "ckpgName": clean_str(ws_all.cell(r, h_ckpg).value, "MISSING"),
            "jymName": clean_str(ws_all.cell(r, h_jym).value, "MISSING"),
            "octNovPdfName": clean_str(ws_all.cell(r, h_pdf).value),
            "octNovDays": clean_int(ws_all.cell(r, h_days).value, 0),
            "adminRole": clean_str(ws_all.cell(r, h_admin).value, "User"),
            "guidance": guidance,
        })

    # 3. New_Staff_Enrollment_525Plus (76 slots 525..600)
    ws_new = wb["New_Staff_Enrollment_525Plus"]
    new_enrollments = []
    for r in range(2, ws_new.max_row + 1):
        pno = clean_nullable_int(ws_new.cell(r, 1).value)
        if pno is None:
            continue
        full_name = clean_str(ws_new.cell(r, 2).value)
        on_af4c = clean_str(ws_new.cell(r, 6).value, "Pending")
        on_ckpg = clean_str(ws_new.cell(r, 7).value, "Pending")
        on_jym = clean_str(ws_new.cell(r, 8).value, "Pending")
        added_raw = clean_str(ws_new.cell(r, 9).value, "No").lower()
        added_to_master = added_raw in ("yes", "true", "1")
        sync_status = (
            "Ready & Synced"
            if (on_af4c == "Yes" and on_ckpg == "Yes" and on_jym == "Yes" and added_to_master)
            else ("Pending Machines" if full_name else "Reserved Slot")
        )
        machine_label = clean_str(ws_new.cell(r, 11).value) or full_name[:22]
        new_enrollments.append({
            "personalNo": pno,
            "fullStaffName": full_name,
            "designation": clean_str(ws_new.cell(r, 3).value),
            "department": clean_str(ws_new.cell(r, 4).value),
            "joiningDate": clean_str(ws_new.cell(r, 5).value),
            "onAf4c": on_af4c,
            "onCkpg": on_ckpg,
            "onJym": on_jym,
            "addedToMaster": added_to_master,
            "machineDisplayName": machine_label,
            "overallSyncStatus": sync_status,
            "remarks": clean_str(ws_new.cell(r, 12).value),
        })

    # 4. Do_Not_Use_and_Missing_IDs (Part A: 27 conflicts with Priority & Original Owner Status; Part B: 13 missing IDs)
    ws_blk = wb["Do_Not_Use_and_Missing_IDs"]
    blocked_conflicts = []
    missing_ids = []
    mode = None
    part_a_cols = {}
    for r in range(1, ws_blk.max_row + 1):
        c1 = clean_str(ws_blk.cell(r, 1).value)
        if c1.startswith("PART A"):
            mode = "PART_A"
            continue
        if c1.startswith("PART B"):
            mode = "PART_B"
            continue
        if c1 == "ID" and mode == "PART_A":
            part_a_cols = build_header_map(ws_blk, r)
            continue
        if c1 in ("Official ID", ""):
            continue

        if mode == "PART_A":
            cid = clean_nullable_int(ws_blk.cell(r, 1).value)
            if cid is None:
                continue
            col_cat = find_col(part_a_cols, "category") or 2
            col_pri = find_col(part_a_cols, "priority")
            col_orig_st = find_col(part_a_cols, "original owner status")
            col_af_name = find_col(part_a_cols, "current name on af4c", "af4c") or 3
            col_corr_id = find_col(part_a_cols, "correct official id") or 4
            col_off_name = find_col(part_a_cols, "official staff name") or 5
            col_cdept = find_col(part_a_cols, "department") or 6
            col_rule = find_col(part_a_cols, "rule / action", "action") or 7

            priority = clean_str(ws_blk.cell(r, col_pri).value) if col_pri else ""
            if not priority:
                priority = default_conflict_priority(cid)
            orig_status = clean_str(ws_blk.cell(r, col_orig_st).value) if col_orig_st else ""
            if not orig_status:
                orig_status = default_original_owner_status(cid)

            blocked_conflicts.append({
                "id": cid,
                "category": clean_str(ws_blk.cell(r, col_cat).value),
                "priority": priority,
                "originalOwnerStatus": orig_status,
                "currentNameOnAf4c": clean_str(ws_blk.cell(r, col_af_name).value),
                "correctOfficialId": clean_nullable_int(ws_blk.cell(r, col_corr_id).value),
                "officialStaffName": clean_str(ws_blk.cell(r, col_off_name).value),
                "department": clean_str(ws_blk.cell(r, col_cdept).value),
                "ruleAction": clean_str(ws_blk.cell(r, col_rule).value),
                "isResolved": False,
                "resolvedAt": None,
            })
        elif mode == "PART_B":
            mid = clean_nullable_int(ws_blk.cell(r, 1).value)
            if mid is None:
                continue
            missing_ids.append({
                "officialId": mid,
                "staffName": clean_str(ws_blk.cell(r, 2).value),
                "department": clean_str(ws_blk.cell(r, 3).value),
                "designation": clean_str(ws_blk.cell(r, 4).value),
                "onAf4c": normalize_machine_flag(ws_blk.cell(r, 5).value),
                "onCkpg": normalize_machine_flag(ws_blk.cell(r, 6).value),
                "onJym": normalize_machine_flag(ws_blk.cell(r, 7).value),
                "machineLabelSuggestion": clean_str(ws_blk.cell(r, 8).value),
            })

    # 5. Derived Left & Inactive summary list (119 total: 2 Recent Left + 4 Former Owner Left + 113 Historical Inactive)
    left_and_inactive_ids = sorted(
        [h["personalNo"] for h in historical_ids if h["employmentStatus"] in ("Left / Inactive", "Left (Former Owner)")]
    )

    payload = {
        "schemaVersion": 2,
        "seedVersion": 2,
        "sourceWorkbook": "Complete_Master_Staff_Enrollment_Registry_v2.2.xlsx",
        "staffMaster": staff_master,
        "historicalIds": historical_ids,
        "newEnrollments": new_enrollments,
        "blockedConflicts": blocked_conflicts,
        "missingIds": missing_ids,
        "leftAndInactiveCount": len(left_and_inactive_ids),
    }

    output_json_path.parent.mkdir(parents=True, exist_ok=True)
    with open(output_json_path, "w", encoding="utf-8") as f:
        json.dump(payload, f, indent=2, ensure_ascii=False)

    return payload


if __name__ == "__main__":
    src = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("Complete_Master_Staff_Enrollment_Registry_v2.2.xlsx")
    dst = Path(sys.argv[2]) if len(sys.argv) > 2 else Path("app/src/main/assets/seed_registry.json")
    data = convert_workbook(src, dst)
    active_cnt = sum(1 for s in data["staffMaster"] if s["employmentStatus"] == "Active")
    left_cnt = sum(1 for s in data["staffMaster"] if s["employmentStatus"] == "Left")
    print(
        f"Generated {dst} (v2.2): "
        f"{len(data['staffMaster'])} staff_master ({active_cnt} Active, {left_cnt} Left), "
        f"{len(data['historicalIds'])} historical_ids, "
        f"{len(data['newEnrollments'])} new_enrollments, "
        f"{len(data['blockedConflicts'])} blocked_conflicts, "
        f"{len(data['missingIds'])} missing_ids, "
        f"{data['leftAndInactiveCount']} left_and_inactive"
    )
