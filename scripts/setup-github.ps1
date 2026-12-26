param(
    [string]$Owner = "ChandrShekharJoshi",
    [string]$Repository = "journal-app-backend"
)

$ErrorActionPreference = "Stop"

$ghCommand = Get-Command gh -ErrorAction SilentlyContinue
if (-not $ghCommand) {
    $windowsGh = "C:\Program Files\GitHub CLI\gh.exe"
    if (Test-Path $windowsGh) {
        $ghCommand = $windowsGh
    } else {
        throw "GitHub CLI (gh) is required. Install it with 'winget install --id GitHub.cli'."
    }
}

function Invoke-Gh {
    param(
        [Parameter(ValueFromRemainingArguments = $true)]
        [string[]]$Arguments
    )

    if ($ghCommand -is [System.Management.Automation.ApplicationInfo]) {
        & $ghCommand.Source @Arguments
    } else {
        & $ghCommand @Arguments
    }
    if ($LASTEXITCODE -ne 0) {
        throw "GitHub CLI command failed: gh $($Arguments -join ' ')"
    }
}

Invoke-Gh auth status 2>$null
if ($LASTEXITCODE -ne 0) {
    throw "Run 'gh auth login --web' before executing this script."
}

$apiRepository = "/repos/$Owner/$Repository"

Invoke-Gh api --method PATCH $apiRepository `
    --field visibility=public `
    --field allow_squash_merge=true `
    --field allow_merge_commit=false `
    --field allow_rebase_merge=false `
    --field delete_branch_on_merge=true `
    --field allow_auto_merge=true `
    --field allow_update_branch=true

$rule = @{
    name = "Protected main and dev branches"
    target = "branch"
    enforcement = "active"
    conditions = @{
        ref_name = @{
            include = @("refs/heads/main", "refs/heads/dev")
            exclude = @()
        }
    }
    rules = @(
        @{
            type = "deletion"
        },
        @{
            type = "non_fast_forward"
        },
        @{
            type = "pull_request"
            parameters = @{
                requiredApprovingReviewCount = 1
                dismissStaleReviewsOnPush = true
                requireCodeOwnerReview = true
                requireLastPushApproval = false
                requiredReviewThreadResolution = true
            }
        },
        @{
            type = "required_status_checks"
            parameters = @{
                strictRequiredStatusChecksPolicy = true
                requiredStatusChecks = @(
                    @{
                        context = "Java 21 build and test"
                    },
                    @{
                        context = "CodeQL analysis"
                    },
                    @{
                        context = "Dependency vulnerability review"
                    }
                )
            }
        }
    )
    bypass_actors = @()
}

$existingRulesets = Invoke-Gh api "$apiRepository/rulesets" | ConvertFrom-Json
$matching = @($existingRulesets | Where-Object { $_.name -eq $rule.name })

$payload = $rule | ConvertTo-Json -Depth 10
$payloadFile = [System.IO.Path]::GetTempFileName()
Set-Content -Path $payloadFile -Value $payload -Encoding UTF8

try {
    if ($matching.Count -gt 0) {
        Invoke-Gh api --method PUT "$apiRepository/rulesets/$($matching[0].id)" --input $payloadFile
    } else {
        Invoke-Gh api --method POST "$apiRepository/rulesets" --input $payloadFile
    }
} finally {
    Remove-Item -Path $payloadFile -Force -ErrorAction SilentlyContinue
}

Write-Host "Repository visibility and branch protections requested for $Owner/$Repository."
