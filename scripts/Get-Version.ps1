# SPDX-FileCopyrightText: 2024-2026 Friedrich von Never <friedrich@fornever.me>
#
# SPDX-License-Identifier: MIT

<#
    .SYNOPSIS
        The purpose of this script is to determine the plugin version, and to return it via the standard output.

        It is used during CI builds to generate names for the artifact and for the release.
    .PARAMETER RefName
        Full name of the Git ref being built. If it is a version tag (refs/tags/v*), then the version is taken from it.
        Otherwise, the version is read from the gradle.properties file.
    .PARAMETER RepositoryRoot
        Path to the repository root.
#>
param (
    [string] $RefName,
    [string] $RepositoryRoot = "$PSScriptRoot/.."
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

Write-Host "Determining version from ref `"$RefName`"…"
if ($RefName -match '^refs/tags/v') {
    $version = $RefName -replace '^refs/tags/v', ''
    Write-Host "Pushed ref is a version tag, version: $version"
} else {
    $propertiesFile = "$RepositoryRoot/gradle.properties"
    $content = Get-Content -Raw $propertiesFile
    if (!($content -match 'pluginVersion\s*=\s*([^\r\n]+)')) {
        throw "Cannot read pluginVersion from `"$propertiesFile`"."
    }

    $version = $Matches[1].Trim()
    Write-Host "Pushed ref is not a version tag, got version from the metadata: $version."
}

Write-Output $version
