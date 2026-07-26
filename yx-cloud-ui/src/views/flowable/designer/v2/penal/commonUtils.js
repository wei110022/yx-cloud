export function firstLetterLowercaseString(str) {
  if (str != "" && str != null && str != undefined && typeof str === "string")
    str = str.substring(0, 1).toLowerCase() + str.substring(1);
  return str;
}
