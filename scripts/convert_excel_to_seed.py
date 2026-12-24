#!/usr/bin/env python3
"""
Converts Complete_Master_Staff_Enrollment_Registry.xlsx into
app/src/main/assets/seed_registry.json for the NFC Staff ID Registry Android app.

Usage:
    python scripts/convert_excel_to_seed.py Complete_Master_Staff_Enrollment_Registry.xlsx app/src/main/assets/seed_registry.json
"""

import json
import sys
from pathlib import Path
import openpyxl
import pandas as pd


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


def convert_workbook(excel_path: Path, output_json_path: Path) -> dict:
    xls = pd.ExcelFile(excel_path)
    required_sheets = {
        "Staff_Master",
        "Dashboard_Summary",
        "Complete_All_451_IDs",
        "New_Staff_Enrollment_525Plus",
        "Do_Not_Use_and_Missing_IDs",
    }
    missing_sheets = required_sheets - set(xls.sheet_names)
    if missing_sheets:
        raise ValueError(f"Missing required worksheet(s): {sorted(missing_sheets)}")

    wb = openpyxl.load_workbook(excel_path, data_only=True)

    ws_master = wb["Staff_Master"]
    staff_master = []
    for r in range(2, ws_master.max_row + 1):
        pno = clean_nullable_int(ws_master.cell(r, 2).value)
        if pno is None:
            continue
        staff_master.append({
            "srNo": clean_int(ws_master.cell(r, 1).value, len(staff_master) + 1),
            "personalNo": pno,
            "staffName": clean_str(ws_master.cell(r, 3).value),
            "designation": clean_str(ws_master.cell(r, 4).value),
            "department": clean_str(ws_master.cell(r, 5).value, "Other / Verify"),
            "rosterTier": clean_str(ws_master.cell(r, 6).value, "Official Master"),
            "onAf4c": normalize_machine_flag(ws_master.cell(r, 7).value),
            "onCkpg": normalize_machine_flag(ws_master.cell(r, 8).value),
            "onJym": normalize_machine_flag(ws_master.cell(r, 9).value),
            "machineSyncStatus": clean_str(ws_master.cell(r, 10).value, "Synced All 3"),
            "notes": clean_str(ws_master.cell(r, 11).value),
        })

    ws_all = wb["Complete_All_451_IDs"]
    historical_ids = []
    for r in range(2, ws_all.max_row + 1):
        pno = clean_nullable_int(ws_all.cell(r, 1).value)
        if pno is None:
            continue
        historical_ids.append({
            "personalNo": pno,
            "recommendedCleanName": clean_str(ws_all.cell(r, 2).value),
            "department": clean_str(ws_all.cell(r, 3).value, "Unassigned / OUR COMPANY"),
            "designation": clean_str(ws_all.cell(r, 4).value),
            "registryStatus": clean_str(ws_all.cell(r, 5).value),
            "af4cName": clean_str(ws_all.cell(r, 6).value, "MISSING"),
            "ckpgName": clean_str(ws_all.cell(r, 7).value, "MISSING"),
            "jymName": clean_str(ws_all.cell(r, 8).value, "MISSING"),
            "octNovPdfName": clean_str(ws_all.cell(r, 9).value),
            "octNovDays": clean_int(ws_all.cell(r, 10).value, 0),
            "adminRole": clean_str(ws_all.cell(r, 11).value, "User"),
            "guidance": clean_str(ws_all.cell(r, 12).value),
        })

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

    ws_blk = wb["Do_Not_Use_and_Missing_IDs"]
    blocked_conflicts = []
    missing_ids = []
    mode = None
    for r in range(1, ws_blk.max_row + 1):
        c1 = clean_str(ws_blk.cell(r, 1).value)
        if c1.startswith("PART A"):
            mode = "PART_A"
            continue
        if c1.startswith("PART B"):
            mode = "PART_B"
            continue
        if c1 in ("ID", "Official ID", ""):
            continue

        if mode == "PART_A":
            cid = clean_nullable_int(ws_blk.cell(r, 1).value)
            if cid is None:
                continue
            blocked_conflicts.append({
                "id": cid,
                "category": clean_str(ws_blk.cell(r, 2).value),
                "currentNameOnAf4c": clean_str(ws_blk.cell(r, 3).value),
                "correctOfficialId": clean_nullable_int(ws_blk.cell(r, 4).value),
                "officialStaffName": clean_str(ws_blk.cell(r, 5).value),
                "department": clean_str(ws_blk.cell(r, 6).value),
                "ruleAction": clean_str(ws_blk.cell(r, 7).value),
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

    payload = {
        "schemaVersion": 1,
        "sourceWorkbook": excel_path.name,
        "staffMaster": staff_master,
        "historicalIds": historical_ids,
        "newEnrollments": new_enrollments,
        "blockedConflicts": blocked_conflicts,
        "missingIds": missing_ids,
    }

    output_json_path.parent.mkdir(parents=True, exist_ok=True)
    with open(output_json_path, "w", encoding="utf-8") as f:
        json.dump(payload, f, indent=2, ensure_ascii=False)

    return payload


if __name__ == "__main__":
    src = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("Complete_Master_Staff_Enrollment_Registry.xlsx")
    dst = Path(sys.argv[2]) if len(sys.argv) > 2 else Path("app/src/main/assets/seed_registry.json")
    data = convert_workbook(src, dst)
    print(
        f"Generated {dst}: "
        f"{len(data['staffMaster'])} staff_master, "
        f"{len(data['historicalIds'])} historical_ids, "
        f"{len(data['newEnrollments'])} new_enrollments, "
        f"{len(data['blockedConflicts'])} blocked_conflicts, "
        f"{len(data['missingIds'])} missing_ids"
    )
